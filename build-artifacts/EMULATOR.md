# Run FVBR1CK Atelier on the Android Studio Emulator

This is the fastest way to actually see the app running with no phone
handshaking, no USB cables, and no platform-tools PATH dance. The
emulator is a full Android image running in a window on your machine —
you tap the buttons with your mouse, the app behaves exactly as it
would on a Pixel.

## 1. Install Android Studio

1. Go to https://developer.android.com/studio
2. Download the Windows installer
3. Run it, accept the defaults, and let it finish
4. On first launch, choose "Standard" install — it downloads the SDK,
   platform tools, and an emulator image for you

## 2. Create a phone-shaped virtual device

1. Open Android Studio
2. Click "More Actions" → "Virtual Device Manager" (or the phone icon in
   the toolbar)
3. Click "Create device"
4. Pick "Pixel 7" (or any Pixel) → click "Next"
5. Pick a system image: API 34 (UpsideDownCake), x86_64 — the one with
   "Google Play" is fine. The "Google APIs" image (no Play) is faster
   to boot and also works
6. Click "Next", name the device, click "Finish"

## 3. Boot the emulator

1. In the Device Manager, click the green play ▶ button next to your
   new Pixel
2. The first boot takes a minute or two — wait for the home screen to
   appear (you'll see a "finished booting" notification)
3. Leave the emulator window open

## 4. Install FVBR1CK Atelier

You have two options. The fast one is the drag-and-drop:

1. Open File Explorer
2. Navigate to:
   `C:\Users\<you>\.z\workspaces\colinjameson\Projects\FVBR1CK_APP_Android\build-artifacts\`
   (the actual path on the Windows side may differ — the APK is
   `FVBR1CK-Atelier-debug.apk`)
3. Drag `FVBR1CK-Atelier-debug.apk` onto the running emulator window
4. Wait for the "App installed" toast in the emulator
5. Tap the "Atelier" icon on the emulator's home screen to launch

If drag-and-drop doesn't work, use the ADB install route:

1. Open a PowerShell terminal
2. `cd "C:\Users\<you>\AppData\Local\Android\Sdk\platform-tools"`
3. `.\adb devices` — you should see one `emulator-5554` device
4. `.\adb install -r "C:\full\path\to\FVBR1CK-Atelier-debug.apk"`
5. Tap the Atelier icon to launch

## 5. Test the app

On launch, you should see the "MODULE · 01 · Body Dimension Capture"
intro screen. From there:

- Tap **Use Demo Dimensions** — skips the camera scan, jumps straight
  to the designer with pre-populated measurements
- **SURPRISE ME** — generates a random outfit
- Tap a **garment chip** in the bottom rail — adds that piece
- **WARDROBE** — list, add, delete garments and saved looks
- **FABRICS** — swap fabric/color on the current category

## 6. (Optional) Install ARCore for 3D body scan

The intro screen also has a **Download ARCore** button that opens a
GitHub link. If you want to try the actual camera scan instead of demo
mode:

1. Tap the "Download ARCore" button on the intro screen
2. Your browser opens the GitHub release page
3. Download `Google_Play_Services_for_AR_1.51.0.apk`
4. Drag that APK onto the emulator (same way as above)
5. Back in the app, tap **Begin Scan**

The emulator's virtual camera will give you a colored test pattern, not
a real body — so the scan will mostly fall through to demo dimensions.
That's fine for verifying the app doesn't crash.

## Common gotchas

- **Emulator is slow to boot the first time.** Give it 2–3 minutes.
- **"App not installed" errors.** Uninstall the old Atelier from the
  emulator's app drawer, then drag the new APK in. The signing keys
  change between debug builds.
- **Drag-and-drop installs nothing.** The emulator might be off-screen
  or behind another window. Bring the emulator to the front first.
- **The Filament 3D viewport shows "AVATAR VIEWPORT" placeholder
  text.** That's expected — the runtime engine is gated behind a
  compileOnly dep in this build, so the 3D model isn't rendered yet.
  All other screens work normally.
