"""Collect an N001.28 candidate for human review on one physical USB phone."""

import argparse
import hashlib
import json
import re
import subprocess
import time
from datetime import datetime, timezone
from pathlib import Path


PACKAGE = "app.sherdil.trial.local"
ACTIVITY = "app.sherdil.trial.TrialActivity"


class Stop(Exception):
    pass


def require(condition, reason):
    if not condition:
        raise Stop(reason)


def run(*args):
    try:
        result = subprocess.run(args, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL,
                                timeout=90, text=True, errors="replace")
    except (OSError, subprocess.TimeoutExpired):
        raise Stop("Tool unavailable or timed out") from None
    require(result.returncode == 0, "Command failed. Check the APK, tools and single USB target")
    return result.stdout.strip()


def offline(adb, serial):
    require(adb("shell", "am", "get-current-user") == "0", "Use the primary Android user")
    require(adb("get-serialno") == serial, "USB target changed")
    require(adb("shell", "settings", "get", "global", "airplane_mode_on") == "1", "Airplane mode required")
    require(adb("shell", "settings", "get", "global", "wifi_on") in ("0", "3"), "Turn off Wi-Fi")
    network = adb("shell", "dumpsys connectivity | grep 'Active default network:'")
    require(network == "Active default network: none", "A default network is active or unknown")
    radio = adb("shell", "dumpsys telephony.registry | grep 'mDataConnectionState='")
    require(set(re.findall(r"mDataConnectionState=(-?\d+)", radio)) == {"0"}, "Mobile data active or unknown")


def collect(apk, aapt2):
    require(apk.is_file(), "Missing local trial APK")
    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    manifest = run(aapt2, "dump", "badging", apk)
    require(manifest.startswith(f"package: name='{PACKAGE}'") and
            f"launchable-activity: name='{ACTIVITY}'" in manifest, "Wrong package or launcher")
    permissions = run(aapt2, "dump", "permissions", apk)
    require(permissions.splitlines()[:1] == [f"package: {PACKAGE}"] and
            "android.permission.INTERNET" not in manifest + permissions, "Cannot verify an offline APK")

    serial = run("adb", "-d", "get-serialno")

    def adb(*args):
        return run("adb", "-s", serial, *args)

    require(serial and ":" not in serial and not serial.lower().startswith(("emulator", "unknown"))
            and adb("get-devpath").startswith("usb:"), "One physical USB phone required")

    def prop(name):
        return adb("shell", "getprop", name)

    model = prop("ro.product.model")
    hardware = prop("ro.hardware")
    require(model and hardware and all(prop(key) in ("", "0") for key in ("ro.kernel.qemu", "ro.boot.qemu"))
            and not re.search("emulator|goldfish|ranchu|cuttlefish|sdk_gphone|android sdk|genymotion",
                              model + " " + hardware, re.I), "Emulator or unknown device")
    device = dict(model=model, android=prop("ro.build.version.release"), abi=prop("ro.product.cpu.abi"))
    require(all(value and serial not in value for value in device.values()), "Missing or invalid device details")
    offline(adb, serial)

    require("Success" in adb("install", "-r", "--user", "0", str(apk)).splitlines(), "Install failed")
    installed = adb("shell", "pm", "path", "--user", "0", PACKAGE)
    match = re.fullmatch(r"package:(/data/app/[A-Za-z0-9_./=~+-]+/base\.apk)", installed)
    require(match and adb("shell", "sha256sum", match[1]).startswith(digest + " "), "Installed APK mismatch")
    offline(adb, serial)
    require(adb("shell", "pm", "clear", "--user", "0", PACKAGE) == "Success", "Trial storage clear failed")
    since = adb("shell", "date", "+%s")
    require(since.isdecimal(), "Missing device clock")
    launch = adb("shell", "am", "start", "-W", "--user", "0", "-n", f"{PACKAGE}/{ACTIVITY}")
    total = re.search(r"^TotalTime: (\d+)$", launch, re.M)
    require(total and "Status: ok" in launch.splitlines() and
            ("LaunchState:" not in launch or "LaunchState: COLD" in launch.splitlines()),
            "Cold launch unconfirmed")
    pid = adb("shell", "pidof", PACKAGE)
    require(pid.isdecimal(), "Trial process missing")
    for _ in range(45):
        logs = adb("logcat", "-d", "-b", "main", "-v", "raw", "--pid=" + pid,
                   "-T", since + ".000", "-s", "SherdilTrial:I")
        turns = re.findall(r"^rotation frameNs=(\d+) activeNs=(\d+) degrees=(\d+(?:\.\d+)?(?:E-?\d+)?) ticks=(\d+)$",
                           logs, re.M)
        if turns and int(turns[-1][1]) >= 8_000_000_000:
            break
        time.sleep(1)
    markers = ["Filament and gltfio JNI initialized", "scene=triangle open",
               "scene=triangle update count=1", "scene=triangle draw count=1"]
    require([line for line in logs.splitlines() if line in markers] == markers and len(turns) == 2
            and int(turns[0][1]) == 0 and int(turns[-1][1]) >= 8_000_000_000
            and int(turns[-1][0]) - int(turns[0][0]) >= int(turns[-1][1])
            and all(int(t) == int(a) * 30 // 1_000_000_000 for _, a, _, t in turns),
            "Incomplete startup or rotation trace")
    offline(adb, serial)
    return dict(utc=datetime.now(timezone.utc).isoformat(), device=device, package=PACKAGE, apk_sha256=digest,
                route="USB, airplane mode, Wi-Fi off, mobile disconnected, install, clear, am start -W, triangle",
                am_total_ms=int(total[1]),
                markers=markers, rotation=[dict(frame_ns=int(f), active_ns=int(a), degrees=float(d), ticks=int(t))
                                          for f, a, d, t in (turns[0], turns[-1])],
                review="Pending physical and visual review")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, allow_abbrev=False)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--aapt2", default="aapt2")
    parser.add_argument("--install-and-clear-local-trial", action="store_true", required=True,
                        help=f"Install the APK and erase all data for {PACKAGE} only")
    args = parser.parse_args()
    try:
        print(json.dumps(collect(args.apk.resolve(), args.aapt2), indent=2))
    except Stop as exc:
        parser.exit(1, f"Stopped. {exc}\n")
