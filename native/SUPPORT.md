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

## Rebuild both Android packages from a clean checkout

Use JDK 17, SDK platform 35, Build Tools 34.0.0 and 35.0.0, and a primed Gradle cache. Set `ANDROID_HOME`, `JAVA_HOME` and `GRADLE_USER_HOME` before starting. From the repository root, export a fresh native checkout. The revision below pins the initial renderer-host check. For a later candidate replace it with that candidate's full commit ID.

```sh
set -eu
rev=18d2b94177bd9f2d8867cf723195858be6e58bcc
work=$(mktemp -d)
git clone --local --no-checkout . "$work/repo"
git -C "$work/repo" sparse-checkout set native
git -C "$work/repo" checkout --detach "$rev"
cd "$work/repo/native"
test -z "$(git status --porcelain)"
./gradlew --offline --no-build-cache --max-workers=2 -PtrialBuildId="$rev" \
    :app:assembleDebug :trial:assembleDebug :trial:assembleLocalRelease
tools="$ANDROID_HOME/build-tools/35.0.0"
for apk in app/build/outputs/apk/debug/app-debug.apk \
           trial/build/outputs/apk/debug/trial-debug.apk \
           trial/build/outputs/apk/localRelease/trial-localRelease.apk
do
    "$tools/apksigner" verify "$apk"
    "$tools/aapt2" dump badging "$apk" | grep "^package: "
    sha256sum "$apk"
done
```

On the pinned revision Gradle executed 120 tasks. The three signature checks succeeded. The packages were `app.sherdil.game`, `app.sherdil.trial` and `app.sherdil.trial.local` respectively. These are locally test-signed variants. This checks how to reproduce the build, without promising byte identity across signing environments. Keep the digest of the exact installed candidate for device checks.
