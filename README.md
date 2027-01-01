# IRON RIFT
**Original 3D arcade fighting prototype for Unity C# / Android.**  
A late-1990s low-poly fighting-game homage with original fighters, arena geometry, branding and effects. No assets, code, characters, or stages from existing games.

## Quick start (free tools)
1. Install **Unity Hub** and **Unity 2022.3 LTS** (project authored for 2022.3.20f1; use a supported 2022.3 patch). Select Android Build Support, Android SDK & NDK Tools, and OpenJDK. Unity Personal is subject to Unity's eligibility terms.
2. Clone/download the repository; add **this repository folder** to Unity Hub as an existing project. Wait while Unity imports the project and creates its normal local caches.
3. Select **Iron Rift → Open Arena Scene** and click Play. All characters, stage geometry, camera, HUD and effects are generated at runtime. No asset-store purchases.
4. Select **Iron Rift → Run Core Tests**. The Console reports each test.
5. Select **Iron Rift → Build Android APK**. The build script runs tests, selects IL2CPP/ARM64, uses the local debug signer, and writes `Builds/IronRift-v0.1.0.apk`. Android 6+ minimum; install via adb or transfer to your phone. This is a sideload development APK, not a store release.
6. Optional terminal: `Unity -batchmode -quit -projectPath /path/to/IronRift -buildTarget Android -executeMethod IronRift.Editor.IronRiftBuild.BuildAndroid -logFile build.log`.

The source is portable and has no network dependency at runtime. No Android permissions beyond Unity defaults are requested. Physical device and Unity Editor execution are required before declaring the APK verified.

**Android APK installation and release steps:** [INSTALL_ANDROID.md](INSTALL_ANDROID.md).

## Features
- **Six original fighters**: Kestrel, Sable, Atlas, Volt, Onyx, Iris. Distinct palette, silhouette, reach, movement speed, damage scale and profile-specific signature super (different timing, reach, hit level and/or launch properties); shared core move library with profile tuning.
- **Three procedural arenas:** Foundry 09, Neon Transit, Ember Court. Faceted geometry, directional lighting, retro 640×360 framebuffer, scanlines, dynamic camera and hit particles.
- **28 moves/profile**, eight dial strings, 60-Hz frame simulation, high/mid/low strike levels, directional special buffer, throw and throw escape.
- Forward/back, double tap dash, crouch/guard, jump and real XZ movement using sidestep buttons; collision and arena boundaries; attacks lock direction unless tracking.
- 100 HP, 0–100 energy, 25% damage multiplier while in Overdrive, red aura, super meter consumption; no guard chip damage.
- Launcher, airborne juggle scaling, knockdown/recovery, counter hits, wall stun, simultaneous trades, timeouts and best-of-three.
- Five game modes: arcade 5-rival run, short story text + rival run, survival one-round fights with 18 HP recovery, training with dummy behavior/frame readout/energy refill, local versus with split touch or keyboards.
- Five CPU difficulties with seeded decision making. Offline persistent settings and win count.
- Original procedural sound effects; no soundtrack or voice acting in this prototype.

## Controls
Touch D-pad is **relative to opponent**: F forward, B backward, D down. Hold B/G to block high/mid; hold D to crouch, block low and duck high. Jump avoids lows. Sidestep evades linear hitboxes; tracking strikes follow.

| Action | Android | P1 keyboard | P2 keyboard (local) |
|---|---|---|---|
| Movement | F/B/D/DF pad | A/D/S (world left/right), W | arrows |
| Dash | F, neutral, F within 15 frames | double-tap toward rival | double arrow toward rival |
| Jump | J | W / Space | Up |
| Sidestep | S← / S→ | Q / E | numpad 7 / 9 |
| Guard | G / B | G / back | numpad 0 / back |
| Left punch | 1 | 1 | numpad 1 |
| Right punch | 2 | 2 | numpad 2 |
| Left kick | 3 | 3 | numpad 3 |
| Right kick | 4 | 4 | numpad 4 |
| Throw / escape | T | T | numpad 6 |
| Super | R | R | numpad 5 |
| Launcher | D → DF → F + 2 | S, S+toward, toward+2 | equivalent arrows |
| Power charge | B → F + 1+2 | away, toward + 1+2 | equivalent arrows |
| Pause | II | Esc | Esc |

Strings: **112, 344, 1234, 214, 311, 442, 2314, 412**. Press inputs in order while the preceding move plays. Follow-ups start on cancel windows after active frames. Input history is bounded: 23 frames for motion, three frames for punch chord, 66 frames for dialed buttons. Unblockable charge has 43 startup frames, so sidestep or interrupt.

## Architecture
```
Assets/Scripts/Core/         Engine-independent C# rules and data
  CombatData.cs               Profile, move definitions, hit types, frame counts
  InputBuffer.cs              Directions, chords, dial buffer
  FightSimulation.cs          60-Hz combat, hit resolution, rounds
  ComputerOpponent.cs         Five-level AI
Assets/Scripts/Presentation/ Unity layer (runtime world, fighter poses, input,
                              sound effects, UI, camera, particles)
Assets/Resources/IronRift/   Original runtime shaders
Assets/Scripts/Tests/        Core test suite shared by Unity and .NET
Assets/Editor/               Unity menu and Android build entry point
Tools/CoreTests/             .NET 8 executable test harness
.github/workflows/          Public-repo core CI
```
The simulation has no Unity API references. Edit `MoveCatalog` and `Roster` to extend combat data. The view consumes events and never decides damage. The combat hitboxes use range/lateral-width and vertical overlap checks against procedural hurtzones; they are not mesh collisions. The scene is bootstrapped at runtime.

## Testing
Run `dotnet run --project Tools/CoreTests/CoreTests.csproj --configuration Release` on .NET 8. The same test suite runs from Unity. See [TESTING.md](TESTING.md) for coverage, known scope limits and device checklist.

## Status
Source prototype, intended for Unity 2022.3 LTS. Full Unity import/build, GPU rendering, Android signing/install and on-device multi-touch are pending until executed in a Unity-capable environment. This is not a finished commercial fighting game; animation is procedural and balance is a starting point. Online multiplayer, licensed content, cinematics, music, voice acting, complex skeletal art, and store release are outside this version.

## Native Android APK alternative
A separate Java / Android native port is available in [NativeAndroid](NativeAndroid/README.md) alongside the retained Unity source. [Download signed native APK](NativeAndroid/releases/IronRift-v0.2.0-Native.apk). This alternative uses the original Iron Rift rules and procedural 3D graphics without requiring a Unity license. Version 0.2 adds original fighter illustrations, console-style mobile controls, Burst, and more detailed faceted combat models. Its 35 JVM combat/control tests passed and package signing was verified; physical Android testing remains pending.
