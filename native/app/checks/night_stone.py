"""Check the two southern copings and the sight picture over the east wall at 120 m."""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZipFile

import numpy as np
from PIL import Image

from night_assets import read


def walls(apk):
    with ZipFile(apk) as package, package.open("assets/landscape/pehli.bin") as stream:
        if stream.read(4) != b"SDN1":
            raise ValueError("Missing mission terrain")
        stream.seek(81 * 111 * 4 + 512 * 704 + 768 * 1152, 1)
        for _ in range(read(stream, ">I")[0]):
            key = read(stream, ">q6f")[0]
            n, k = read(stream, "<II")
            data = stream.read(n * 20)
            stream.read(k * 2)
            if key in (204, 205, 210, 216):
                yield key, np.frombuffer(data, [("p", "<3f"), ("tint", "4u1"), ("uv", "<2u2")])


def inspect(entries, output):
    failed = []
    seen = set()
    for key, vertices in entries:
        seen.add(key)
        _, y, z = vertices["p"].T
        height = y - np.clip((142.5 - z) / 6, 0, 4)
        finish = vertices["uv"][:, 0]
        # The 14 cm coping shares its bottom edge with the masonry. The
        # western incline keeps its bare top and its existing fieldstone.
        cap = finish != 20971
        expected = 45875 if key in (210, 216) else 0
        if (not cap.any() or cap.all() or np.any(finish[cap] != expected) or
                height[cap].min() < 2.0599 or height[~cap].max() > 2.0601 or
                not np.isclose(height[cap].max(), 2.2, atol=.0001)):
            failed.append(key)
    if seen != {204, 205, 210, 216}:
        raise ValueError("Missing perimeter stone")
    with Image.open(output.with_name(f"{output.stem}-90.png")) as still:
        if still.size != (1280, 720) or still.mode != "RGB":
            raise ValueError("Use night_replay --distant and its original PNG still")
        light = np.asarray(still) @ [.2126, .7152, .0722]
    # Frame 90 holds the full zoom. Sample the coping, body and wet foot to
    # the left of the guard. Excessive texture can hide him against the wall.
    crest = light[340:342, 452:612]
    stones = light[344:362, 452:612]
    foot = light[367:371, 452:612]
    guard = np.median(light[349:368, 619:625]) - np.median(light[349:368, 629:633])
    snow = (crest > 134).mean()
    print(f"Invalid wall finishes {failed}, bright coping {snow:.1%}, coping deviation {crest.std():.1f}, "
          f"stone deviation {stones.std():.1f}, foot contrast {stones.mean()-foot.mean():.1f}, guard {guard:.1f}")
    if (failed or not .20 <= snow <= .80 or crest.std() < 8 or not 6 <= stones.std() <= 14 or
            stones.mean() - foot.mean() < 10 or guard < 38):
        raise ValueError("Lost the broken snow, stonework or clear sight of the guard")


if __name__ == "__main__":
    cli = ArgumentParser(description=__doc__)
    cli.add_argument("apk", type=Path)
    cli.add_argument("output", type=Path, help="Output path passed to night_replay --distant")
    args = cli.parse_args()
    inspect(walls(args.apk), args.output)
