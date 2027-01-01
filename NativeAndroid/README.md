# Iron Rift — Native Android Edition

**Playable, signed APK built**: [IronRift-v0.2.0-Native.apk](releases/IronRift-v0.2.0-Native.apk).  
This is the Java/Android alternative to the Unity C# project, which is retained unchanged at the repository root. The Android port uses a real perspective-projected 3D faceted geometry renderer drawn through Android Canvas instead of Unity/GPU meshes. It includes a 60-tick simulation, six original fighters and their signature supers, three arenas, high/mid/low guard rules, movement and sidesteps, launch/juggles, eight strings, 28 attacks per fighter, charge/Overdrive, throw and escape, KO/timeout, training, local split touch versus, five AI levels, arena bounds, offline persistent settings and original one-shot sound effects. Original full-body illustrated fighter selection and faceted, articulated combat meshes with distinct clothing, skin, hair, cybernetic armor and colors. The illustrations are not 3D meshes, and the gameplay characters are simplified geometric versions, not identical to the concept art. Story is a short character narrative and rival progression, not cutscenes. No online multiplayer or soundtrack.

## Install and play
1. Download the APK from the link above, then open it from Downloads.
2. Android may prompt you to allow installation from your browser/file manager; enable it only for the install if needed, then turn it off again.
3. Open **Iron Rift**; Play → select fighter and opponent → Fight. Optional mode, arena and AI difficulty settings are on the selection screen.
4. Controls: left directional pad (left/right move; hold away to guard; up jump; down crouch; upper diagonals sidestep). Right diamond: □ 1 left punch, △ 2 right punch, × 3 left kick, ○ 4 right kick. Combine 1+3 or 2+4 for throw/escape. Dedicated Burst activates the signature super at 100 energy. QCF D→DF→F+2 launcher; B→F+1+2 charge. Use Training to study the frame display and refill energy.
5. The native APK has its own package ID `com.ironrift.nativegame`, min Android 6 / API 23, target API 35; the manifest requests **zero Android permissions**. No ads, login, internet or storage permissions.
6. This development APK is signed; installation, input feel, performance and appearance on a physical device have not been verified in the authoring environment. Test it before distributing widely.

## Actual verification
- 35/35 Java simulation tests passed (see `tests/TEST-RESULTS.txt`).
- App classes compiled, DEX generated, resources and binary manifest linked.
- APK ZIP integrity valid and v1/v2/v3 signatures verified using apksigner.
- Launcher Activity and no requested runtime permissions verified using aapt2.
- Android SDK implementation-jar compilation gave D8 library-resolution warnings for standard Java interfaces; DEX generation succeeded. Device runtime is still unverified.
- Checksum and signed APK in `releases/`. Development signing key not committed. Updating this exact package on a device requires the matching signing key; otherwise uninstall/reinstall (loses local preferences).

## Source/build
- `src/com/ironrift/nativegame/GameCore.java`: engine-independent deterministic game rules.
- `Poly3D.java`: software 3D geometry and camera, stage and articulated fighters.
- `GameView.java`: menu, HUD, touch controls, AI and event/presentation coordination.
- `MainActivity.java`: Android entry point and lifecycle.
- `res/`, `assets/`: original six-fighter illustration atlas (WebP), app icon and synthesized SFX (no music).
- `tests/CoreTests.java`: JVM core tests.

Use JDK and Android SDK build tools with `build.sh` (a standard platform android.jar, aapt2, R8/D8 jar, apksigner jar, zip and keytool). Export `ANDROID_JAR`, `AAPT2`, `R8_JAR`, `APKSIGNER_JAR`; optionally set `DEBUG_KEYSTORE` to your development key and `OUT_DIR`. Run `bash build.sh`. The script compiles, tests, packages and signs a debug APK. For reproducible updates, save the debug key privately. The native edition does not require Unity or a Unity license.

Run only core tests:
```sh
mkdir -p build/tests
javac -d build/tests src/com/ironrift/nativegame/GameCore.java src/com/ironrift/nativegame/ControlLayout.java tests/CoreTests.java
java -cp build/tests com.ironrift.nativegame.CoreTests
```
