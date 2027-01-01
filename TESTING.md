# Verification and acceptance checklist

## Automated suite
The exact engine-independent C# files are compiled by the .NET 8 harness and are also invoked by the Unity editor menu. The test runner covers 32 cases: catalogue validation, move/guard/dash/jump/sidestep, tracking, body collision/boundary, exact startup and one-hit active window, limb mapping, high/mid/low rules, 3/4-hit strings, launcher, juggle scaling, charge, counter, energy, Overdrive, super, throw/escape, knockdown, wall, trades, round/timer/draw, training, and all five AI levels. See the CI output for the actual pass count. The initial authoring environment had neither Unity, .NET SDK nor Mono; source/meta/manifest static validation succeeded, but the C# suite and Android build were not executed there. GitHub Actions may require a manual Run workflow.

## Manual Unity/Android acceptance (not executed in authoring environment)
- Open the scene and press Play; no compiler exceptions or missing-shader materials.
- On 16:9, 20:9 and tablet screens, verify HUD and touch controls fit. Rotate landscape, background/resume and pause safely.
- Test all six characters and three stages, then all five modes. Observe camera tracking and smooth pose transitions.
- Drag through D/DF/F and press 2, then B/F plus both punches. Test multi-touch using two fingers. Verify all moves' hit/block/effect behavior and range.
- Run a training round through each string and all four attack buttons; check frame counts and energy. Compare visual hit timing with the simulation.
- Confirm sound levels, red aura and electric impact effects, no gameplay/network permissions.
- Verify local versus on split touch screens and keyboards.
- Confirm round score, timeout, draw, match end, next-rival flow, survival carry-over, and player prefs after relaunch.
- Build signed development APK via Unity using installed Android SDK/NDK/JDK, install on ARM64 Android, check 60 Hz simulation on device and profiler measurements.
- If build fails, inspect Editor.log; preserve diagnostics and fix source rather than claiming passing results.

## Known prototype limitations
- Shared animation rig and archetype moves, profile-specific tuning (not 168 completely unique animations). Wall stun is implemented; no elaborate collision meshes or cinematics.
- The engine is fixed 60 Hz; visual frame rate depends on device. No online synchronization or rollback.
- Sound is original synthesized effects only (no music, voice-over or licensed assets).
- Runtime procedural creation makes the project self-contained but first scene loading may be slower than a production asset pipeline.
- The code has not been tested against Unity's Android backend in the authoring environment; use device checklist before distributing.
