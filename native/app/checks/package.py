"""Verify the packaged Android manifest and native libraries without a handset."""
import argparse
from pathlib import Path
import struct
import subprocess
import zipfile

MACHINES = {"arm64-v8a": 183, "x86_64": 62}
ABIS = {"debug": {"arm64-v8a", "x86_64"}, "release": {"arm64-v8a"}}


def verify(apk, variant, tools):
    badging = subprocess.check_output([tools / "aapt2", "dump", "badging", apk], text=True)
    fields = set(badging.splitlines())
    minimum = {"minSdkVersion:'26'", "sdkVersion:'26'"}  # aapt2 renamed this field in 35.
    if fields.isdisjoint(minimum) or "targetSdkVersion:'35'" not in fields:
        raise ValueError("Expected minimum API 26 and target API 35 in packaged manifest")
    if ("application-debuggable" in fields) != (variant == "debug"):
        raise ValueError("Wrong build type")
    libs = {}
    with zipfile.ZipFile(apk) as package:
        for item in package.infolist():
            if not (item.filename.startswith("lib/") and item.filename.endswith(".so")):
                continue
            _, abi, name = item.filename.split("/")
            if abi not in ABIS[variant] or name in libs.setdefault(abi, set()):
                raise ValueError(f"Unexpected or duplicate native library {item.filename}")
            with package.open(item) as library:
                header = library.read(20)
            if (len(header) != 20 or header[:6] != b"\x7fELF\x02\x01"
                    or struct.unpack_from("<HH", header, 16) != (3, MACHINES[abi])):
                raise ValueError(f"Expected a 64-bit {abi} shared object in {item.filename}")
            libs[abi].add(name)
    if libs.keys() != ABIS[variant] or "libfilament-jni.so" not in libs["arm64-v8a"]:
        raise ValueError(f"Missing Filament or required ABIs for {variant}: {libs}")
    if any(names != libs["arm64-v8a"] for names in libs.values()):
        raise ValueError("Different native libraries across packaged ABIs")
    subprocess.run([tools / "zipalign", "-c", "-P", "16", "4", apk], check=True)
    print(variant, "min=26 target=35", sorted(libs), sorted(libs["arm64-v8a"]), "aligned")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("build_tools", type=Path)
    parser.add_argument("variant", choices=ABIS)
    parser.add_argument("apk", type=Path)
    args = parser.parse_args()
    verify(args.apk, args.variant, args.build_tools)
