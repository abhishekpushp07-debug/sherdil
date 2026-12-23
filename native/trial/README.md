# Optimized local trial

Run from `native/` with the [Android toolchain](../SUPPORT.md), a populated Gradle cache and one connected arm64-v8a or x86_64 Android target. The trial packages its mesh, texture and compiled materials.

```sh
./gradlew --offline :trial:assembleLocalRelease
adb install -r trial/build/outputs/apk/localRelease/trial-localRelease.apk
adb shell am start -W -n app.sherdil.trial.local/app.sherdil.trial.TrialActivity
adb logcat -d -s SherdilTrial:I
```

Check the current launch for JNI initialization, a valid OpenGL engine and a rotating three-colour triangle inside the ring. R8 writes the name mapping and merged consumer rules to `trial/build/outputs/mapping/localRelease/` in `mapping.txt` and `configuration.txt`.

The non-debuggable `localRelease` variant uses Android's debug signing configuration for local testing only. It installs separately from the regular trial. Distribution signing and physical phone performance require separate checks.
