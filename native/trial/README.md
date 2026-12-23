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

## Physical airplane-mode check

Connect one unlocked physical phone over USB with its primary Android user (user 0) active. Enable airplane mode and disable Wi-Fi. Use the optimized APK above and Python 3.10 or later from `native/`. **This command installs the APK for user 0 and clears that user’s storage for `app.sherdil.trial.local` once the installed hash matches.** It leaves device settings unchanged.

```sh
python3 -B trial/tools/cold_launch.py --install-and-clear-local-trial \
  --apk trial/build/outputs/apk/localRelease/trial-localRelease.apk \
  --aapt2 "$ANDROID_HOME/build-tools/35.0.0/aapt2" > /tmp/sherdil-cold-launch.json
```

Watch the first launch through a full turn. Review the phone, offline state and visible motion against the JSON before accepting any evidence. The recorded Android launch time measures activity startup. The two rotation samples show submitted animation timing. Neither confirms what appeared on the screen.
