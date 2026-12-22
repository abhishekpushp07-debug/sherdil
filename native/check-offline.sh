#!/bin/sh
# Run only in this script's private Linux network namespace. Gradle needs loopback.
set -eu
cd "$(dirname "$0")"
exec unshare --user --map-current-user --keep-caps --net sh -eu -c '
    ip link set lo up
    test "$(ip -o link show | wc -l)" -eq 1
    test -z "$(ip route show)"
    test -z "$(ip -6 route show default)"
    ip -brief link show
    ./gradlew --offline --no-daemon --no-build-cache --no-configuration-cache \
        --console plain -Pkotlin.compiler.execution.strategy=in-process \
        clean :app:assembleDebug :app:assembleRelease
    test -s app/build/outputs/apk/debug/app-debug.apk
    test -s app/build/outputs/apk/release/app-release-unsigned.apk
'
