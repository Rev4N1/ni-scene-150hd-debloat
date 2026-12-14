# Projector debloat (NI-SCENE-150HD)

Scripts to debloat and speed up the NI-SCENE-150HD projector over ADB, without root.
Everything is reversible: apps are disabled with `pm disable-user`, never uninstalled.

## Usage
1. Unlock Developer options: gear icon in the stock launcher → More → Settings → Device Preferences →
   About, then press "Android TV OS build" repeatedly until it says you are a developer. Turn on
   USB debugging in Device Preferences → Developer options; the projector then accepts ADB over Wi-Fi on
   port 5555. Find its IP in Settings → Network.
2. Install [Android platform-tools](https://developer.android.com/tools/releases/platform-tools) and run:
   ```sh
   adb connect <ip>:5555
   ./debloat.sh <ip>      # disable the apps in debloat-list.txt
   ./speed.sh <ip>        # no animations, precompile the launcher and main apps
   adb uninstall com.google.android.youtube.tv   # optional: factory YouTube (SmartTube replaces it)
   adb uninstall com.netflix.mediaclient         # optional: factory Netflix
   ```
3. Wait about 30 seconds before restarting the projector, so the disabled state is saved.
4. To undo: `./restore.sh <ip>`.

`packages-stock.txt` is the package list right after a factory reset (factory preloads include Netflix,
YouTube, Aptoide TV, AirPlay and Apowersoft receivers).

Allwinner H723 (`hermes`), 1 GB RAM, Android 14 userdebug. Reports itself as "Pixel 3".
ADB over Wi-Fi is open on port 5555 with no authorization prompt (anyone on the LAN can control it).

## Current state (2026-12-13)
- Everything in `debloat-list.txt` disabled (38 apps + `com.android.nfx`, a hidden factory app with
  no icon and QUERY_ALL_PACKAGES). `com.hx.appcleaner` kept enabled. Sleep and wake tested OK.
  MemAvailable after boot ~460 MB (was ~365 MB).
- Nuvio TV 1.1.1 (armeabi-v7a, from NuvioMedia/NuvioTV) installed and compiled with `speed`.
- Window/transition/animator animation scales = 0.

## Privacy ("de-Chinese-ify")
- After the debloat the projector only talks to Google/Cloudflare; network settings (captive portal, NTP) are stock.
- Factory OTA server: `http://d.szhxws.com` (`ro.product.otaupdateurl`); its updaters are in `debloat-list.txt`.
- `com.hx.bluetoothspeaker` and `com.hx.projectorlauncher` run as the system user (all system permissions);
  `com.android.music` and `com.android.nfx` are factory-installed apps posing as system apps. All disabled.
- CA store is the stock 135 Android roots, nothing vendor-added.
- Factory timezone is Africa/Algiers; set yours: `adb shell settings put global auto_time_zone 0` then
  `adb shell cmd alarm set-timezone Europe/Madrid`.
- Optional tracker blocking for the whole device (Private DNS):
  `adb shell settings put global private_dns_mode hostname` and
  `adb shell settings put global private_dns_specifier dns.adguard-dns.com`.
- Idle timers: menus sleep after 15 min (`secure sleep_timeout` 900000 caps `system screen_off_timeout`);
  during playback it sleeps after 4 h without remote input. To save lamp life, use 2 h:
  `adb shell settings put secure attentive_timeout 7200000`.
  A factory reset sets both idle timers to "never"; restore 15 min with
  `adb shell settings put system screen_off_timeout 3600000` and `adb shell settings put secure sleep_timeout 900000`.
- Turn off the screensaver. It is on by default and points to `com.android.dreams.basic`, which the list
  disables:
  `adb shell settings put secure screensaver_enabled 0` and `adb shell settings put secure screensaver_activate_on_sleep 0`.
- Turn off ADB over Wi-Fi when done (Settings → Developer options).

## Chrome and WebView
Chrome 131 is the factory WebView provider. The factory Google WebView (95) is too old for Android 14; only
after the Play Store updates it (check `adb shell dumpsys webviewupdate` lists it as "Valid") switch and
disable Chrome, or apps that show web pages break:
```sh
adb shell cmd webviewupdate set-webview-implementation com.google.android.webview
adb shell pm disable-user --user 0 com.android.chrome
```

## Do NOT disable
- `com.hx.appcleaner`: the projector hangs when waking from sleep without it.
- `com.android.sdksandbox`, `com.android.adservices.api`, `com.android.statementservice`, `com.android.dynsystem`:
  disabling these left the projector stuck on the boot logo; only a factory reset recovered it.
- `com.android.chrome` while it is the WebView provider (see above).

Factory reset without ADB: unplugged, start powering on, then press and hold the reset pin; the LED goes from red
to blue, keep holding until a circle with Chinese text appears. (Holding the pin while plugging in instead
enters Allwinner USB flashing mode: no LED at all; unplug to leave it.)

## Findings
- **Do not disable `com.hx.appcleaner`.** It is the "running apps" screen (hold Home/Back) and the
  main suspect for the freeze on wake: with the full list disabled, waking from sleep left the
  projector hung (no remote, no Wi-Fi). With everything enabled it wakes fine.
- Sleep = lamp off, fan keeps running, Wi-Fi switched off by SystemUI (ADB drops while asleep).
- Idle timeouts don't turn the lamp fully off. An explicit sleep request (remote key, power menu, an app)
  sets the board's memory mode to `standby` (`PowerManagerService.goToSleepInternal` →
  `ITvServer.setEnv("MEM_MODE", "standby")`); Android's idle and playback timeouts skip that, so the picture
  goes black but the light source stays dimly on until you press something. Auto Keystone 1.3 fixes it.
- Shutdown/Reboot menu sometimes appears on wake: the remote's power key-up is lost while asleep,
  so Android sees a very long press (`VERY_LONG_PRESS_POWER_GLOBAL_ACTIONS`). This is framework
  config; `settings put global power_button_very_long_press` has no effect. While the menu is open the
  projector never goes back to sleep: press Back, or let Auto Keystone close it after 15 seconds.
- Opening the power menu makes the firmware switch off every accessibility service
  (`WindowManager: enableNfxAccessibility false`).
- Disabling and then rebooting immediately did not persist the disabled state: wait ~30 s before rebooting.

## Optional: replace the launcher
[LTvLauncher](https://github.com/leanbitlab-org/LtvLauncher) (open-source FLauncher fork, `armeabi-v7a` build) works well.
The vendor starts its own launcher at boot even when another one is the default, so disable it too:
```sh
adb install LTvLauncher-armeabi-v7a-release.apk
adb shell cmd package set-home-activity com.leanbitlab.ltvL/.MainActivity
adb shell pm disable-user --user 0 io.android.hxlauncher.tv
```
The stock launcher's "auto setup" tile is lost with it. `auto-keystone/` is a tiny app ("Auto Keystone")
that shows up in any launcher and opens the projector's automatic keystone screen
(`com.softwinner.tcorrection/.CheckGsensorActivity`). Get the APK from Releases or build it with
`auto-keystone/build.sh` (Android SDK build-tools 34 + JDK 17), then `adb install auto-keystone.apk`.

Since 1.2 the app also closes the Shutdown/Reboot menu when nothing is chosen for 15 seconds (see
Findings). Since 1.3 it makes idle sleeps turn the lamp fully off: when the "still watching?" warning has
been up for 27 seconds with no key pressed, it requests sleep itself, before the system's timeout does;
any other sleep that happens on its own is followed by the same request. It watches key presses only to
cancel that, and passes them all through. The firmware switches off all accessibility services whenever that menu opens, so the app
switches itself back on, which needs one permission granted over ADB:
```sh
adb shell pm grant io.github.nisceneauto android.permission.WRITE_SECURE_SETTINGS
adb shell settings put secure enabled_accessibility_services io.github.nisceneauto/io.github.nisceneauto.PowerMenuCloser
adb shell settings put secure accessibility_enabled 1
```
To turn it off: `adb shell pm revoke io.github.nisceneauto android.permission.WRITE_SECURE_SETTINGS`, then
switch "Power menu auto-close" off in Settings → Accessibility.

Both launchers use about 75 MB of RAM; the gain is a cleaner home screen, not memory.
Undo: `adb shell pm enable io.android.hxlauncher.tv` and `adb shell cmd package set-home-activity io.android.hxlauncher.tv/.MainActivity`.

## Scripts
`debloat.sh <ip>` disables `debloat-list.txt`, `restore.sh <ip>` re-enables it, `speed.sh <ip>` sets
animations to 0 and precompiles the main apps. Set `ADB=C:/platform-tools/adb.exe` on Windows.
