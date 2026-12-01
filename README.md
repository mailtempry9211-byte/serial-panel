# Serial Panel

**Serial Panel** is a touch-friendly Android app (dark theme, portrait-optimized) that connects to a microcontroller dev board over **USB OTG serial (115200 baud, 8N1)** so you can send commands and read output without typing in a tiny terminal.

You do **not** need Android Studio or any command-line tools on your computer. GitHub Actions builds the Android APK for you automatically in the cloud.

---

## 1. Publish These Files to GitHub (Using the Editor GUI Only)

Follow these steps inside this editor's **Source Control** panel (no terminal commands required):

1. Open the **Source Control** panel on the left sidebar (the icon that looks like a branching line, usually the third icon down).
2. If you see a button that says **Initialize Repository** or **Publish to GitHub**, click **Publish to GitHub** (if it asks to initialize a Git repository first, click **Initialize Repository**).
3. If prompted to sign in to GitHub, click **Allow** and finish signing in through your browser.
4. When asked for a repository name, type something like `serial-panel` and choose **Publish to GitHub private repository** or **Publish to GitHub public repository** (either works with GitHub Actions).
5. If there are uncommitted files listed under **Changes**:
   - Type a short message in the **Message** box at the top (for example: `Initial Serial Panel app`).
   - Click the **Commit** button (or the checkmark icon). If asked whether to stage all changes automatically, click **Yes** / **Always**.
   - Click **Sync Changes** / **Push** (or **Publish Branch**) so all files are uploaded to GitHub.

> **Tip:** Make sure you see `.github/workflows/build.yml` and `gradlew` inside your GitHub repository on github.com after pushing.

---

## 2. Download the Built APK from GitHub Actions

Every time you push to GitHub, GitHub Actions automatically builds `app-debug.apk`.

1. Open your repository page on **github.com** in your web browser.
2. Click the **Actions** tab near the top of the page.
3. Click the latest workflow run (named **Build Android APK** or your commit message).
   - If it has a spinning yellow icon, wait 2–5 minutes until it turns into a **green checkmark**.
   - *(Optional)* You can also trigger a build manually anytime by clicking **Build Android APK** on the left > **Run workflow**.
4. Scroll down to the **Artifacts** section at the bottom of the workflow summary page.
5. Click **`app-debug`** to download the ZIP file containing `app-debug.apk`.
6. Extract/unzip the downloaded file — inside is **`app-debug.apk`**.

---

## 3. Install the APK on Your Android Phone

1. Transfer `app-debug.apk` to your Android phone (or download it directly in your phone's browser from GitHub Actions and unzip it with your phone's **Files** app).
2. Tap **`app-debug.apk`** to open it.
3. Android will say your browser or file manager is not allowed to install unknown apps:
   - Tap **Settings** in that popup.
   - Turn ON **Allow from this source** (or **Install unknown apps**).
   - Go back and tap **Install**.
4. Once installed, open **Serial Panel** from your app drawer.

---

## 4. Connect Your Microcontroller Board via USB OTG

1. Plug a **USB OTG adapter** (or USB-C to USB-C/Micro-USB **data** cable) into your Android phone.
2. Plug the other end into your microcontroller dev board.
3. Android will pop up a dialog asking: *"Allow Serial Panel to access [USB Device]?"*
   - Check *"Always open Serial Panel..."* if shown, and tap **OK**.
4. In the app, the status bar at the top will switch to **Connected** (`115200 8N1`).
   - If you plugged the board in before opening the app, just tap the **Connect** button on the Home screen and accept the USB permission popup.

---

## 5. App Screens Overview

- **Home**: Connection status bar (`Disconnected` / `Permission needed` / `Connected`), quick **Scan All** / **Stop** / **Info** controls, categorized navigation cards (**WiFi**, **Bluetooth**, **Live List**, **Device & Admin**, **Quick Commands**, **Terminal**), and a live log strip at the bottom.
- **WiFi**: Categorized into **Scanners** (`scanall`, `scanap`, `scansta`, `packetcount`, `pingscan`, `arpscan`, `portscan`, `mactrack`, `wardrive`), **Sniffers** (`sniffbeacon`, `sniffprobe`, `sniffdeauth`, `sniffpmkid`, `sniffraw`, `sniffpwn`, `sniffpinescan`, `sniffmultissid`, `sniffsae`, `remoteid`, `foxhunt`), **Attacks** (`deauth`, `beacon`, `probe`, `badmsg`, `sleep`, `sae`, `csa`, `quiet`, `evilportal`, `karma`), and **Tools** (channel `1–14` chips, SSID generator, MAC randomizer/cloner, Join WiFi, CSI motion).
- **Bluetooth**: Categorized into **Sniffers** (`sniffbt`, AirTag, iBeacon, Flipper, Flock, Meta, Skimmers), **BLE Spam** (`sourapple`, `applejuice`, `google`, `samsung`, `windows`, `flipper`, `all`), and **AirTag & Lists** (`list -b`, `list -t`, `list -f`, `spoofat`, `findmy`).
- **Live List (Targets & Lists)**: Filter chips for `APs (-a)`, `Stations (-c)`, `SSIDs (-s)`, `BLE (-b)`, `Flippers (-f)`, `AirTags (-t)`, `Probes (-p)`, and `IPs (-i)`. Tap **Refresh** to list targets, tap any parsed row to toggle selection (`select <flag> <index>`), or use **Select All** / **Clear**. Unparseable lines are shown as raw text so nothing is lost.
- **Device & Admin**: Device `info`, `help`, `settings`, `reboot`, NeoPixel LED color/rainbow presets, screen `brightness`, GPS/NMEA/tracker controls, and SD card `ls` / `save` / `load`.
- **Quick Commands**: Preset and custom buttons (`+` to add, long-press to edit/delete, persisted locally).
- **Terminal**: Full monospace serial console with auto-scroll, **Copy All**, **Clear**, and a raw input box + **Send** button that sends exactly what you type plus a newline.

---

## 6. Troubleshooting

- **Device not detected**
  - Make sure you are using a **data-capable USB cable**, not a **charge-only** cable! Many cheap charging cables lack the data wires inside.
  - Check that your phone supports **USB OTG / USB Host** (some phones also require turning on **OTG Connection** in Android Settings > System / Additional Settings).
  - Try unplugging the cable, waiting 2 seconds, and plugging it back in firmly.
- **"Permission denied"**
  - Tap **Connect** (or **Grant**) on the Home screen and make sure you tap **OK** on Android's USB permission popup.
  - If you accidentally tapped Cancel, unplug the board, plug it back in, and tap **Connect** again.
- **Garbled or gibberish text in Terminal**
  - Serial Panel uses **115200 baud, 8N1**. Make sure your microcontroller firmware is also configured for **115200 baud** (most ESP32 / Arduino sketches use `Serial.begin(115200)`).
  - Brief bootloader text right after power-on (at 74880 baud on some boards) can look garbled for half a second — tap **Clear** in Terminal once the board finishes booting.
- **App crashes or freezes on connect**
  - Unplug the USB cable, force-close **Serial Panel**, reopen it, then plug the board back in and tap **OK** on the USB prompt.
  - Make sure the OTG adapter isn't loose — intermittent USB power drops can disconnect the serial chip mid-handshake.
