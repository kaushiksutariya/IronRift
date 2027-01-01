# Iron Rift development
- Preserve original game identity and assets. No copied commercial-game code, artwork, music, characters or stages.
- Preserve engine-independent core. Presentation reads simulation state/events and does not mutate combat rules except documented training controls.
- All simulation time is fixed 60-Hz ticks. Add deterministic tests for new rules.
- Before committing, run `dotnet run --project Tools/CoreTests/CoreTests.csproj --configuration Release`. Use Unity Editor menu for import/Play/Android build verification. Do not claim an APK or test pass without evidence.
- Current milestone: v0.1 source, automated core tests; Unity import, actual Android APK and device tests are pending. See TESTING.md and README.md.

## Native Android alternative
The separate NativeAndroid/ project is a Java port with a signed development APK in NativeAndroid/releases/. Preserve the Unity source and use the Java test harness and build script for native-only changes. Do not change the signing key or publish any private key. Native core tests passed 31/31; APK signatures/launcher/permission list verified. Device runtime testing remains pending.
