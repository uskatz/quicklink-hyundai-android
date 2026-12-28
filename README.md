# QuickLink for Hyundai Blue Link (USA)

A fast, simple native Android app (Kotlin + Jetpack Compose) with **1-tap remote controls**, **customizable Favorites**, and **real Android Home Screen widgets** for Hyundai USA vehicles (Gas & Hybrid).

## Features
- **Sign in once, no repeated PIN prompts**: Your MyHyundai email, password, and 4-digit Blue Link PIN are stored locally using **Android Keystore (`EncryptedSharedPreferences`)** and sent directly to Hyundai USA's Blue Link API (`api.telematics.hyundaiusa.com`).
- **Big 1-Tap Core Controls**: Start Car, Stop Car, Lock, Unlock, and Horn & Lights with live confirmation polling.
- **Simple Temperature & Climate Controls**: Big `–` / `+` temperature stepper & slider (`62°F–82°F`), engine run duration (`5` or `10 min`), Front Defrost, Rear & Mirrors Heat, Heated Steering Wheel, and Driver/Passenger Seat Heat & Cool.
- **Favorites (Custom Presets)**: Comes with *Winter Warm-Up*, *Summer Cool*, and *Quick Start*, plus full Create / Edit / Delete support — and 1-tap **"Pin as Widget"**.
- **3 Native Android Home Screen Widgets** (with in-app **Widget Studio** & 1-tap pinning):
  1. **1-Tap Quick Action Button (2×1 / 1×1)**: Lock, Unlock, Start, Stop, Horn & Lights, or any saved Favorite — tap directly on your home screen without opening the app.
  2. **4-Button Quick Control Bar (4×1)**: 4 customizable quick buttons side-by-side.
  3. **Car Command Card (4×2)**: Live lock/engine/fuel status + Refresh + 4 customizable quick buttons.
- **Built-in Demo Mode**: Explore the app, edit favorites, and test home screen widgets before connecting your Hyundai account.

## Installing on Your Android Phone
1. Transfer `app/build/outputs/apk/debug/app-debug.apk` to your Android phone (or install via USB with `adb install app/build/outputs/apk/debug/app-debug.apk`).
2. Allow installing from your browser/file manager if prompted.
3. Open **QuickLink**, sign in once with your MyHyundai credentials & 4-digit PIN (or tap **Try Demo Mode**), and head to the **Widgets** tab to pin quick widgets straight to your home screen!

## Building from Source
```bash
gradle testDebugUnitTest assembleDebug
```
Or open the `QuickLinkAndroid` folder directly in Android Studio.
