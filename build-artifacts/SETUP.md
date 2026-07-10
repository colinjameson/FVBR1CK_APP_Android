# Sideloading Atelier on Android — step by step

This is what works on a phone that doesn't have Google Play. You'll
need a Windows / Mac / Linux computer with the platform-tools in your
PATH, and a USB cable.

## 1. Grab platform-tools (the `adb` binary)

Download: https://developer.android.com/studio/releases/platform-tools

It comes as a zip. Unzip it somewhere stable. The result looks like
`platform-tools/adb.exe` (Windows) or `platform-tools/adb` (Mac/Linux).

## 2. Add it to your PATH

### Windows 10 / 11
1. Win-key, type **environment variables**, open
   "Edit the system environment variables".
2. Click **Environment Variables…**
3. Under "User variables for \<you\>" select **Path**, then **Edit…**
4. **New**, paste the full path to the `platform-tools` folder
   (e.g. `C:\platform-tools\platform-tools`).
5. OK, OK, OK. **Close every PowerShell window and open a new one** —
   the old one doesn't see the new PATH.

### Mac / Linux
Add this line to `~/.zshrc` (or `~/.bashrc`):
```
export PATH="$HOME/platform-tools:$PATH"
```
Then `source ~/.zshrc` or open a fresh terminal.

## 3. Verify

```bash
adb version
```

If you see `Android Debug Bridge version 1.0.41` (or similar) you're good.

## 4. Enable USB debugging on the phone

1. **Settings → About phone**, tap **Build number** 7 times.
2. **Settings → System → Developer options** (the menu appears once
   step 1 is done).
3. Enable **USB debugging**.
4. Plug the phone in. A popup asks "Allow USB debugging from this
   computer?" — check **Always allow** and tap OK.

## 5. Confirm the phone is seen

```bash
adb devices
```

Expected output:
```
List of devices attached
<serial>    device
```

If it says `unauthorized` the phone popup was missed — replug the cable
and accept the prompt. If nothing appears, try a different USB cable
(data cables, not charge-only) and set USB mode to **File transfer / MTP**
in the phone's notification shade.

## 6. Install Atelier

```bash
adb install -r ~/Downloads/FVBR1CK-Atelier-debug.apk
```

`-r` reinstalls while keeping existing data. Drop it if you want a
clean install.

## 7. (Optional) ARCore for 3D scans

The main APK does NOT need ARCore. If you want to try the body scan
later:

```bash
adb install -r ~/Downloads/Google_Play_Services_for_AR_1.51.0.apk
```

## If `adb install` says "App not installed"

Common cause: a previous install with a different signing key. The
`adb install -r` won't downgrade keys.

Fix: uninstall first.
```bash
adb uninstall io.xtinct.fvbr1ck
adb install -r ~/Downloads/FVBR1CK-Atelier-debug.apk
```

If you're installing via the phone's file manager instead, enable
"Install unknown apps" for that file manager:
**Settings → Apps → [file manager] → Install unknown apps → Allow.**

## Grabbing crash logs

If Atelier crashes on launch:
```bash
adb logcat --pid=$(adb shell pidof -s io.xtinct.fvbr1ck) -v time
# or
adb logcat -v time | grep -iE "fatal|androidruntime|atelier|fvbr1ck|filament|arcore|pose"
```
