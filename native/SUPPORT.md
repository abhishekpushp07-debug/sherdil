# Sherdil Android support

These are packaging targets. Actual device and gameplay support still need physical proof under the [phone policy](../docs/v2/PHONE.md).

| APK | Minimum Android | Target API | Packaged native architectures |
|---|---|---|---|
| Debug | Android 8.0 (API 26) | 35 | arm64-v8a and x86_64 |
| Release | Android 8.0 (API 26) | 35 | arm64-v8a |

A 64-bit ARM operating system is required on the intended handset. Confirm the OS ABI list for the measured retail variant. A 64-bit chip can run a 32-bit operating system. The emulator architecture stays out of the release APK. Emulator results cannot establish phone performance.

The first real native dependency is the Filament renderer. Its four-architecture input lets us test the filters before building a scene. Packaging the library establishes neither JNI loading nor a working surface. Match the loader and material compiler to the renderer at N001.11–12. The unsigned release package is for inspection only.

## Check the packages

Open this directory in Android Studio. Use JDK 17, Android SDK platform 35, and build tools 34.0.0 for the Gradle build. The alignment check uses build tools 35.0.0 or later. Run with Python 3.10 or newer from this directory.

```sh
./gradlew :app:assembleDebug :app:assembleRelease
tools="$ANDROID_HOME/build-tools/35.0.0"
python3 -B app/checks/package.py "$tools" debug app/build/outputs/apk/debug/app-debug.apk
python3 -B app/checks/package.py "$tools" release app/build/outputs/apk/release/app-release-unsigned.apk
```

The checks read the APK's merged manifest, validate each shared object's architecture and require the full expected ABI set. File names alone cannot pass. Check the compressed download, installed footprint and runtime memory separately during device trials.

## Repeat an offline build on Linux

Select an installed JDK 17, set `ANDROID_HOME` and use the same dedicated Gradle user home for both commands. Do not share it with a running Gradle daemon. Its cache lock cannot be negotiated across the network boundary. The first run downloads the wrapper, plugins, compiler, runtime dependencies and release lint tools. The second requires util-linux, iproute2 and permission to create unprivileged user and network namespaces.

```sh
export GRADLE_USER_HOME="$HOME/.gradle-sherdil-check"
./gradlew --no-daemon :app:assembleDebug :app:assembleRelease
./check-offline.sh
```

The second command creates an isolated network with only loopback for local Gradle communication. It cleans the app outputs and disables remote dependency resolution, build caches and reuse of a running build daemon. It fails if isolation is unavailable. A successful build proves the current dependency cache suffices. Repeat after dependency or SDK changes.
