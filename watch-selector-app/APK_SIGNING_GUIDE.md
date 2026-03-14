# APK-ready signing and install guide

## What you need
- Android Studio installed on your Windows PC or Mac
- USB cable or wireless debugging to your Android phone
- Developer options enabled on the phone
- USB debugging enabled on the phone

## Fastest route to an installable APK
1. Open Android Studio
2. Choose **Open** and select the `watch-selector-app` folder
3. Wait for Gradle sync to finish
4. In Android Studio choose:
   - **Build**
   - **Build Bundle(s) / APK(s)**
   - **Build APK(s)**
5. When the build completes click **Locate**
6. Copy the generated APK to your phone
7. Open it on the phone and allow installation from that source

Typical output path:
`app/build/outputs/apk/debug/app-debug.apk`

## Proper signed release APK
1. In Android Studio choose:
   - **Build**
   - **Generate Signed Bundle / APK**
2. Select **APK**
3. Create a new keystore if you do not already have one
4. Save the keystore somewhere secure
5. Complete the key details and passwords
6. Choose the **release** build variant
7. Finish the wizard

Typical signed output path:
`app/release/`
or
`app/build/outputs/apk/release/app-release.apk`

## Recommended settings
- Signature versions: V1 and V2
- Build type: release
- Minify: leave off unless you want to optimise later

## Install on your Android phone
### Option 1: USB transfer
- Copy the APK to the phone
- Tap the APK in Files
- Allow install from unknown apps for that file manager if prompted
- Install

### Option 2: Direct from Android Studio
- Connect the phone with USB debugging enabled
- Click **Run** in Android Studio
- Android Studio will install the app directly

## If Android blocks the install
Go to:
- **Settings**
- **Security** or **Apps** depending on phone brand
- **Install unknown apps**
- Allow the relevant app, usually Files, Chrome, or Drive

## If Gradle sync fails
Usually one of these is the issue:
- Android Studio not updated enough
- JDK mismatch
- Internet blocked during first dependency download

Use current Android Studio and let it manage the correct Gradle and JDK versions automatically.

## If you want a truly self-installing experience
APK files on Android are never fully silent-install for normal users. Android still requires the user to confirm installation unless the device is managed or rooted. So the realistic deliverable is a signed APK that the phone can install locally with one tap and one confirmation.
