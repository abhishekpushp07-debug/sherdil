# Chowki 7 checks

Work from `native/`. The survey is an exploratory camera. The mission clock and the player rig are independent of the survey. A pass here gives no credit for physical phone play.

## Build a local preview

Use JDK 17, SDK 35 and the versions in the Gradle catalog. Leave the default debug variant unchanged for ordinary development. The optional trimmed debug variant removes unused Kotlin and Filament code to reduce installation work on software emulators. It uses the local Android debug key.

```sh
./gradlew --offline -Psherdil.trimPreview=true :app:packageDebug --rerun :app:auditDebugOfflineApk
apk=app/build/outputs/apk/debug/app-debug.apk
python3 -B app/checks/chowki_assets.py "$apk"
```

The APK check examines actual asset entries, the sampler names, the two shadow planes, and every vertex and index against its batch bounds. A regenerated material needs Filament 1.70.2 matc version 70 and `MATC=/path/to/matc sh app/materials/build.sh`. Review [texture provenance](../materials/SOURCES.md) when changing assets.

## Test only the affected geometry

```sh
./gradlew --offline :terrain:test --tests 'app.sherdil.game.ridges.*' --tests 'app.sherdil.game.bake.*'
./gradlew --offline :app:testDebugUnitTest --tests 'app.sherdil.game.expedition.*'
```

For an optional host check use Linux with EGL, ModernGL, NumPy and Pillow. Use the same source revision as the APK. This reads the APK mesh and maps, and adapts the fragment source in `valley.mat` to desktop GLSL. It compares culled and uncropped geometry at eight compass headings and checks that the full turn returns to the starting frame. The adaptation cannot validate Filament JNI, mobile shader precision, driver support, or the Android overlay.

```sh
python3 -B app/checks/chowki_orbit.py "$apk" /tmp/chowki-wide --size 960x540
python3 -B app/checks/chowki_orbit.py "$apk" /tmp/chowki-square --size 720x720
```

## Test the actual material in Android

Use a disposable landscape AVD with OpenGL ES 3.0 or above. Install the APK and start a fresh activity at the title. Substitute that emulator's serial below. The smoke check verifies the focused package, taps the title, looks for three submitted frames in the same process and writes a PNG. Inspect it for the path and mountains. Drag on the right to turn and hold the left stick forward to walk. Confirm that the ground texture stays anchored and that the compass follows the turn.

```sh
adb -s emulator-5554 install -r "$apk"
adb -s emulator-5554 shell am start -n app.sherdil.game/.MainActivity
python3 -B app/checks/chowki_emulator.py emulator-5554 /tmp/chowki-android.png
```

A visible title alone misses graphics initialization failures. The texture upload path must request `Texture.Usage.GEN_MIPMAPPABLE` on every texture for which it calls `generateMipmaps`. Filament 1.70.2 aborts the process when the flag is missing.
