# Install and play Iron Rift on Android

**Build status:** source-only until a Unity Android build succeeds. There is no verified prebuilt APK in this commit. Download an APK only from a verified Iron Rift GitHub Release once built.

## For players (once the APK is attached)
1. Open [Iron Rift Releases](https://github.com/kaushiksutariya/IronRift/releases).
2. Download `IronRift-v0.1.0.apk` from Assets (not the Source code ZIP).
3. Tap the APK. If Android asks, allow **Install unknown apps** temporarily for the browser or file manager you used. This is an Android installer setting, not a permission requested by Iron Rift.
4. Tap **Install**, then **Open**. Switch the installer setting off again when finished.
5. The app opens in landscape. Choose Play, select a fighter and mode, then Begin Fight.

No login, internet, SMS, microphone, camera, location, contacts, accessibility, or broad storage permission is needed. Touch input, rendering and app-private settings require no runtime permission dialog. The APK is ARM64, Android 6+; the actual merged manifest must be checked after building.

## For developers (Windows/Unity Personal)
- Install Unity Hub, Unity 2022.3 LTS, Android Build Support, SDK & NDK tools, OpenJDK. Activate an eligible Unity license in Hub.
- Open this repository in Unity. Choose **Iron Rift → Run Core Tests** and **Iron Rift → Build Android APK**.
- Output: `Builds/IronRift-v0.1.0.apk`, debug-signed for sideloading. Check the build log and install on your own Android device first.
- Optional command-line Windows script: `powershell -NoProfile -File .\Tools\Build-Android.ps1 -UnityExe "C:\Program Files\Unity\Hub\Editor\2022.3.20f1\Editor\Unity.exe"`
- Use Android SDK `apkanalyzer manifest permissions Builds/IronRift-v0.1.0.apk` or `aapt dump permissions Builds/IronRift-v0.1.0.apk` to inspect the generated manifest. Verify `apksigner verify --verbose Builds/IronRift-v0.1.0.apk`.

## Attach the compiled APK to GitHub
1. Verify the APK installed and played on ARM64 Android.
2. In the GitHub repository, go to Releases → Draft a new release.
3. Tag `v0.1.0`, select the tested source commit, name it Iron Rift v0.1.0 Prototype.
4. Upload `Builds/IronRift-v0.1.0.apk` and its SHA-256 checksum, then publish the release. Do **not** commit APK/keystore files into source history.
5. Alternatively, use the authenticated GitHub CLI locally:
   ```powershell
   gh auth login
   gh release create v0.1.0 Builds/IronRift-v0.1.0.apk Builds/IronRift-v0.1.0.apk.sha256 --repo kaushiksutariya/IronRift --title "Iron Rift v0.1.0 Prototype" --notes "Android 3D arcade prototype; debug-signed for sideloading." --target main
   ```
   Only publish a successfully built and device-tested APK. No Unity license or signing credentials should ever be committed to this public repository.
