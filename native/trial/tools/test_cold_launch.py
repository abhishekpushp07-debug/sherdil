"""Host-only fixtures. No command may reach a real Android device."""

import hashlib
import json
import unittest
from pathlib import Path
from unittest.mock import patch

import cold_launch as launch


class ColdLaunchTest(unittest.TestCase):
    def setUp(self):
        self.calls = []
        self.responses = {
            "dump badging": "package: name='app.sherdil.trial.local' versionCode='1'\n"
                             "launchable-activity: name='app.sherdil.trial.TrialActivity'",
            "dump permissions": "package: app.sherdil.trial.local",
            "get-serialno": "PRIVATE-SERIAL",
            "get-devpath": "usb:1-1",
            "am get-current-user": "0",
            "ro.kernel.qemu": "",
            "ro.boot.qemu": "",
            "ro.hardware": "phone",
            "ro.product.model": "Test handset",
            "ro.product.cpu.abi": "arm64-v8a",
            "ro.build.version.release": "14",
            "airplane_mode_on": "1",
            "wifi_on": "0",
            "dumpsys connectivity": "Active default network: none",
            "dumpsys telephony.registry": "mDataConnectionState=0",
        }

    def fake(self, *args):
        command = " ".join(map(str, args))
        self.calls.append(command)
        if args[0] == "adb":
            if args[1] == "-d":
                self.assertEqual(("get-serialno",), args[2:])
            else:
                self.assertEqual(("-s", self.responses["get-serialno"]), args[1:3])
        for key, result in self.responses.items():
            if key in command:
                return result
        self.fail(f"Unexpected command {command}")

    def test_unsafe_inputs_stop_before_install_clear_or_start(self):
        for key, bad in (
            ("dump badging", "package: name='another.package'"),
            ("dump permissions", "uses-permission: name='android.permission.INTERNET'"),
            ("get-serialno", "emulator-5554"), ("get-devpath", "tcp:5555"),
            ("ro.kernel.qemu", "1"), ("ro.boot.qemu", "1"), ("ro.hardware", "ranchu"),
            ("am get-current-user", "10"), ("airplane_mode_on", "0"), ("wifi_on", "1"),
            ("dumpsys connectivity", "Active default network: 120"),
            ("dumpsys telephony.registry", "mDataConnectionState=0\nmDataConnectionState=2"),
        ):
            with self.subTest(key=key), patch.dict(self.responses, {key: bad}), \
                    patch.object(launch, "run", self.fake), self.assertRaises(launch.Stop):
                launch.collect(Path(__file__), "aapt2")

    def test_only_matching_install_can_clear_and_export_scoped_markers(self):
        apk = Path(__file__)
        digest = hashlib.sha256(apk.read_bytes()).hexdigest()
        clear = "adb -s PRIVATE-SERIAL shell pm clear --user 0 app.sherdil.trial.local"
        self.responses.update({
            "install -r --user 0": "Success",
            "pm path --user 0": "package:/data/app/local/base.apk",
            "sha256sum": "wrong  /data/app/local/base.apk",
            clear: "Success",
            "date +%s": "1700000000",
            "am start -W --user 0": "Status: ok\nLaunchState: COLD\nTotalTime: 421",
            "pidof": "123",
            "logcat": "PRIVATE-LOG\nFilament and gltfio JNI initialized\nscene=triangle open\n"
                      "scene=triangle update count=1\nscene=triangle draw count=1\n"
                      "rotation frameNs=42 activeNs=0 degrees=0.0 ticks=0\n"
                      "rotation frameNs=8000000042 activeNs=8000000000 degrees=0.0 ticks=240",
        })
        with patch.object(launch, "run", self.fake):
            with self.assertRaises(launch.Stop):
                launch.collect(apk, "aapt2")
            self.assertNotIn(clear, self.calls)
            self.responses["sha256sum"] = digest + "  /data/app/local/base.apk"
            report = launch.collect(apk, "aapt2")
        self.assertEqual(1, self.calls.count(clear))
        self.assertEqual(digest, report["apk_sha256"])
        self.assertEqual(240, report["rotation"][-1]["ticks"])
        self.assertNotIn("PRIVATE", json.dumps(report))
        self.assertIn("Pending", report["review"])

        for old, broken in (("frameNs=8000000042", "frameNs=42"), ("ticks=240", "ticks=0")):
            with self.subTest(broken=broken), patch.object(launch, "run", self.fake), \
                    patch.dict(self.responses, {"logcat": self.responses["logcat"].replace(old, broken)}), \
                    self.assertRaises(launch.Stop):
                launch.collect(apk, "aapt2")


if __name__ == "__main__":
    unittest.main()
