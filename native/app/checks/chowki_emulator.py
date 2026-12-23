"""Smoke test an installed build, starting at Sherdil's visible title on a disposable landscape AVD."""
from pathlib import Path
import argparse
import re
import struct
import subprocess
import time

APP = "app.sherdil.game"


def smoke(serial, output, seconds, mission=False):
    if output.exists():
        raise FileExistsError(output)
    if not re.fullmatch(r"emulator-[0-9]+", serial):
        raise ValueError("Use a local Android emulator")

    def adb(*args):
        return subprocess.run(["adb", "-s", serial, *args], check=True,
                              capture_output=True, timeout=120).stdout

    def shell(*args):
        return adb("shell", *args).decode().strip()

    def foreground():
        window = shell("dumpsys", "window", "windows")
        if not any("mCurrentFocus=" in line and APP + "/" in line for line in window.splitlines()):
            raise RuntimeError("Sherdil is not the focused app")

    def screenshot():
        data = adb("exec-out", "screencap", "-p")
        if not data.startswith(b"\x89PNG\r\n\x1a\n") or not data.endswith(b"IEND\xaeB`\x82"):
            raise RuntimeError("Incomplete screencap")
        return data

    if shell("getprop", "ro.kernel.qemu") != "1":
        raise RuntimeError("Emulator required")
    pid = shell("pidof", "-s", APP)
    if not pid.isdigit():
        raise RuntimeError("Open the Sherdil title screen first")
    foreground()
    title = screenshot()
    width, height = struct.unpack(">II", title[16:24])
    if height > width:
        raise RuntimeError("Use landscape or square geometry")
    def logs():
        return adb("logcat", "-d", "--pid=" + pid, "-s", "SherdilValley:I",
                   "AndroidRuntime:E", "Filament:E", "libc:F").decode(errors="replace")

    if "Ready " in logs():
        raise RuntimeError("Use a fresh app process for this title test")
    foreground()
    shell("input", "tap", str(width // 2), str(int((.735 if mission else .86) * height)))
    start = time.monotonic()
    while time.monotonic() - start < seconds:
        events = logs()
        if any(text in events for text in ("Fatal signal", "Precondition", "FATAL EXCEPTION", "Cannot ")):
            raise RuntimeError(events[-1500:])
        if "Ready " in events:
            if mission and "PehliRaat" not in events:
                raise RuntimeError("Mission selection opened the wrong scene")
            foreground()
            frame = screenshot()
            if frame == title or shell("pidof", "-s", APP) != pid:
                raise RuntimeError("Title did not change or the process restarted")
            output.write_bytes(frame)
            print("Three frames submitted. Inspect the captured landscape:", output)
            return
        if shell("pidof", "-s", APP) != pid:
            raise RuntimeError("Process changed before the valley appeared")
        time.sleep(2)
    raise TimeoutError("No Ready marker after entering the valley")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("serial")
    parser.add_argument("output", type=Path)
    parser.add_argument("--timeout", type=int, default=150)
    parser.add_argument("--mission", action="store_true")
    args = parser.parse_args()
    smoke(args.serial, args.output, args.timeout, args.mission)
