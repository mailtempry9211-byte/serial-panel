package com.serialpanel.app.serial

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.hoho.android.usbserial.driver.UsbSerialDriver
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction

data class TxEvent(
    val command: String,
    val timestampMs: Long
)

sealed interface ConnectionStatus {
    val label: String

    data class Disconnected(val detail: String? = null) : ConnectionStatus {
        override val label: String = "Disconnected"
    }

    data class PermissionNeeded(val deviceName: String) : ConnectionStatus {
        override val label: String = "Permission needed"
    }

    data class Connected(val deviceName: String) : ConnectionStatus {
        override val label: String = "Connected"
    }
}

internal class LineAccumulator {
    private val decoder = Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPLACE)
        .onUnmappableCharacter(CodingErrorAction.REPLACE)
    private val leftoverBytes = ByteArray(4)
    private var leftoverCount = 0
    private val lineBuilder = StringBuilder()
    private var pendingCr = false

    fun append(bytes: ByteArray, length: Int): List<String> {
        if (length <= 0) return emptyList()

        val combined = ByteArray(leftoverCount + length)
        if (leftoverCount > 0) {
            System.arraycopy(leftoverBytes, 0, combined, 0, leftoverCount)
        }
        System.arraycopy(bytes, 0, combined, leftoverCount, length)

        val byteBuffer = ByteBuffer.wrap(combined)
        val charBuffer = CharBuffer.allocate(combined.size + 1)
        decoder.decode(byteBuffer, charBuffer, false)
        charBuffer.flip()

        leftoverCount = byteBuffer.remaining()
        if (leftoverCount > 0) {
            byteBuffer.get(leftoverBytes, 0, leftoverCount)
        }

        val completed = mutableListOf<String>()
        while (charBuffer.hasRemaining()) {
            val ch = charBuffer.get()
            if (pendingCr) {
                pendingCr = false
                if (ch == '\n') {
                    continue
                }
            }
            when (ch) {
                '\r' -> {
                    completed.add(lineBuilder.toString())
                    lineBuilder.setLength(0)
                    pendingCr = true
                }
                '\n' -> {
                    completed.add(lineBuilder.toString())
                    lineBuilder.setLength(0)
                }
                else -> lineBuilder.append(ch)
            }
        }
        return completed
    }

    fun flushPartial(): String? {
        if (lineBuilder.isEmpty()) return null
        val remaining = lineBuilder.toString()
        lineBuilder.setLength(0)
        return remaining
    }

    fun reset() {
        decoder.reset()
        leftoverCount = 0
        lineBuilder.setLength(0)
        pendingCr = false
    }
}

class SerialManager(private val context: Context) {

    companion object {
        const val BAUD_RATE = 115200
        const val DATA_BITS = UsbSerialPort.DATABITS_8
        const val STOP_BITS = UsbSerialPort.STOPBITS_1
        const val PARITY = UsbSerialPort.PARITY_NONE
        const val MAX_LINES = 500
        private const val READ_TIMEOUT_MS = 200
        private const val WRITE_TIMEOUT_MS = 1000
    }

    private val appContext = context.applicationContext
    private val usbManager = appContext.getSystemService(Context.USB_SERVICE) as UsbManager
    private val actionUsbPermission = "${appContext.packageName}.USB_PERMISSION"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val portLock = Any()
    private val writeMutex = Mutex()

    @Volatile
    private var activePort: UsbSerialPort? = null

    @Volatile
    private var activeDevice: UsbDevice? = null

    @Volatile
    private var pendingPermissionDeviceId: Int? = null

    private var readJob: Job? = null
    private var isRegistered = false

    private val _status = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Disconnected())
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _lines = MutableStateFlow<List<String>>(emptyList())
    val lines: StateFlow<List<String>> = _lines.asStateFlow()

    private val _lineSequence = MutableStateFlow(0L)
    val lineSequence: StateFlow<Long> = _lineSequence.asStateFlow()

    private val _lastSent = MutableStateFlow<TxEvent?>(null)
    val lastSent: StateFlow<TxEvent?> = _lastSent.asStateFlow()

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            when (intent.action) {
                actionUsbPermission -> {
                    val device = IntentCompat.getParcelableExtra(
                        intent,
                        UsbManager.EXTRA_DEVICE,
                        UsbDevice::class.java
                    )
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    pendingPermissionDeviceId = null
                    if (granted && device != null) {
                        val driver = UsbSerialProber.getDefaultProber().probeDevice(device)
                        if (driver != null) {
                            openDriver(driver)
                        } else {
                            _status.value = ConnectionStatus.Disconnected("Unsupported USB serial device")
                        }
                    } else {
                        _status.value = ConnectionStatus.Disconnected("USB permission denied")
                    }
                }

                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    val device = IntentCompat.getParcelableExtra(
                        intent,
                        UsbManager.EXTRA_DEVICE,
                        UsbDevice::class.java
                    )
                    if (activePort == null) {
                        if (device != null) {
                            connectToDevice(device)
                        } else {
                            connect()
                        }
                    }
                }

                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    val device = IntentCompat.getParcelableExtra(
                        intent,
                        UsbManager.EXTRA_DEVICE,
                        UsbDevice::class.java
                    )
                    val current = activeDevice
                    if (device == null || current == null || device.deviceId == current.deviceId) {
                        disconnect("USB device unplugged")
                    }
                }
            }
        }
    }

    fun register() {
        if (isRegistered) return
        val filter = IntentFilter().apply {
            addAction(actionUsbPermission)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(
            appContext,
            usbReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        isRegistered = true
    }

    fun unregister() {
        if (isRegistered) {
            try {
                appContext.unregisterReceiver(usbReceiver)
            } catch (_: IllegalArgumentException) {
            }
            isRegistered = false
        }
    }

    fun handleIntent(intent: Intent?) {
        if (intent?.action == UsbManager.ACTION_USB_DEVICE_ATTACHED) {
            val device = IntentCompat.getParcelableExtra(
                intent,
                UsbManager.EXTRA_DEVICE,
                UsbDevice::class.java
            )
            if (device != null && activePort == null) {
                connectToDevice(device)
            }
        }
    }

    fun connect() {
        if (activePort != null && _status.value is ConnectionStatus.Connected) {
            return
        }
        val drivers = try {
            UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)
        } catch (e: Exception) {
            _status.value = ConnectionStatus.Disconnected(e.message ?: "USB scan failed")
            return
        }

        if (drivers.isEmpty()) {
            _status.value = ConnectionStatus.Disconnected("No USB serial device found")
            return
        }

        connectDriver(drivers.first())
    }

    private fun connectToDevice(device: UsbDevice) {
        val driver = UsbSerialProber.getDefaultProber().probeDevice(device)
        if (driver != null) {
            connectDriver(driver)
        } else {
            connect()
        }
    }

    private fun connectDriver(driver: UsbSerialDriver) {
        val device = driver.device
        if (!usbManager.hasPermission(device)) {
            _status.value = ConnectionStatus.PermissionNeeded(deviceLabel(device))
            if (pendingPermissionDeviceId != device.deviceId) {
                pendingPermissionDeviceId = device.deviceId
                requestUsbPermission(device)
            }
            return
        }
        openDriver(driver)
    }

    private fun requestUsbPermission(device: UsbDevice) {
        val permissionIntent = Intent(actionUsbPermission).apply {
            setPackage(appContext.packageName)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getBroadcast(appContext, 0, permissionIntent, flags)
        try {
            usbManager.requestPermission(device, pendingIntent)
        } catch (e: Exception) {
            pendingPermissionDeviceId = null
            _status.value = ConnectionStatus.Disconnected("Permission request failed: ${e.message}")
        }
    }

    private fun openDriver(driver: UsbSerialDriver) {
        scope.launch {
            val device = driver.device
            val port = driver.ports.firstOrNull()
            if (port == null) {
                _status.value = ConnectionStatus.Disconnected("No serial port found on device")
                return@launch
            }

            closePortOnly()

            val connection = try {
                usbManager.openDevice(device)
            } catch (e: SecurityException) {
                _status.value = ConnectionStatus.PermissionNeeded(deviceLabel(device))
                requestUsbPermission(device)
                return@launch
            } catch (e: Exception) {
                _status.value = ConnectionStatus.Disconnected("Failed to open device: ${e.message}")
                return@launch
            }

            if (connection == null) {
                _status.value = ConnectionStatus.Disconnected("Could not open USB connection")
                return@launch
            }

            try {
                port.open(connection)
                port.setParameters(BAUD_RATE, DATA_BITS, STOP_BITS, PARITY)
                // Keep DTR and RTS low so connected dev boards do not reset on connect.
                try {
                    port.setDTR(false)
                } catch (_: UnsupportedOperationException) {
                } catch (_: IOException) {
                }
                try {
                    port.setRTS(false)
                } catch (_: UnsupportedOperationException) {
                } catch (_: IOException) {
                }

                synchronized(portLock) {
                    activePort = port
                    activeDevice = device
                }
                _status.value = ConnectionStatus.Connected(deviceLabel(device))
                startReadLoop(port)
            } catch (e: Exception) {
                try {
                    port.close()
                } catch (_: Exception) {
                }
                try {
                    connection.close()
                } catch (_: Exception) {
                }
                synchronized(portLock) {
                    activePort = null
                    activeDevice = null
                }
                _status.value = ConnectionStatus.Disconnected("Port error: ${e.message ?: "unknown"}")
            }
        }
    }

    private fun startReadLoop(port: UsbSerialPort) {
        readJob?.cancel()
        readJob = scope.launch {
            val buffer = ByteArray(4096)
            val accumulator = LineAccumulator()
            try {
                while (isActive && activePort === port && port.isOpen) {
                    val bytesRead = port.read(buffer, READ_TIMEOUT_MS)
                    if (bytesRead > 0) {
                        val newLines = accumulator.append(buffer, bytesRead)
                        if (newLines.isNotEmpty()) {
                            appendLines(newLines)
                        }
                    } else {
                        accumulator.flushPartial()?.let { partial ->
                            if (partial.isNotBlank()) {
                                appendLines(listOf(partial))
                            }
                        }
                    }
                }
            } catch (e: IOException) {
                if (activePort === port) {
                    accumulator.flushPartial()?.let { appendLines(listOf(it)) }
                    disconnect("Connection lost")
                }
            } catch (e: Exception) {
                if (activePort === port) {
                    disconnect("Serial read stopped")
                }
            } finally {
                accumulator.reset()
            }
        }
    }

    fun send(command: String): Boolean {
        val port = activePort ?: return false
        if (!port.isOpen) {
            disconnect("Port is closed")
            return false
        }
        val payload = (command + "\n").toByteArray(Charsets.UTF_8)
        _lastSent.value = TxEvent(command = command, timestampMs = System.currentTimeMillis())
        scope.launch {
            writeMutex.withLock {
                val currentPort = activePort
                if (currentPort == null || !currentPort.isOpen) return@withLock
                try {
                    currentPort.write(payload, WRITE_TIMEOUT_MS)
                } catch (e: Exception) {
                    if (activePort === currentPort) {
                        disconnect("Write failed — check USB cable")
                    }
                }
            }
        }
        return true
    }

    fun disconnect(reason: String? = null) {
        readJob?.cancel()
        readJob = null
        pendingPermissionDeviceId = null
        closePortOnly()
        _status.value = ConnectionStatus.Disconnected(reason)
    }

    private fun closePortOnly() {
        val portToClose: UsbSerialPort?
        synchronized(portLock) {
            portToClose = activePort
            activePort = null
            activeDevice = null
        }
        if (portToClose != null) {
            try {
                portToClose.close()
            } catch (_: Exception) {
            }
        }
    }

    fun clearLog() {
        _lines.value = emptyList()
    }

    private fun appendLines(newLines: List<String>) {
        if (newLines.isEmpty()) return
        _lines.update { existing ->
            val combined = existing + newLines
            if (combined.size > MAX_LINES) {
                combined.takeLast(MAX_LINES)
            } else {
                combined
            }
        }
        _lineSequence.update { it + newLines.size }
    }

    private fun deviceLabel(device: UsbDevice): String {
        val product = device.productName?.trim().orEmpty()
        if (product.isNotEmpty()) return product
        val vid = device.vendorId.toString(16).uppercase().padStart(4, '0')
        val pid = device.productId.toString(16).uppercase().padStart(4, '0')
        return "USB $vid:$pid"
    }

    fun release() {
        disconnect()
        unregister()
        scope.cancel()
    }
}
