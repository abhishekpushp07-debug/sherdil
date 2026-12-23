"""N040.05. Read the folded lip of the middle bags in night_replay's uncompressed stills."""
from argparse import ArgumentParser
from io import BytesIO
from pathlib import Path
from struct import Struct
from zipfile import ZipFile

import numpy as np
from PIL import Image

from chowki_orbit import camera
from night_assets import read


def gathers(apk):
    with ZipFile(apk) as package:
        stream = BytesIO(package.read("assets/landscape/pehli.bin"))
    if stream.read(4) != b"SDN1":
        raise ValueError("Missing mission terrain")
    stream.seek(8991 * 4 + 512 * 704 + 768 * 1152, 1)
    for _ in range(read(stream, ">I")[0]):
        key = read(stream, ">q6f")[0]
        n, k = read(stream, "<II")
        if key != 201:
            stream.seek(20 * n + 2 * k, 1)
            continue
        # NightPosts lowers the top course 34 mm at a gathered end. The
        # fabric of adjacent sacks overlaps by 44 mm on the shared seam.
        vertices = Struct("<2f8xH2x").iter_unpack(stream.read(20 * n))
        ends = np.unique([x for x, y, u in vertices if u == 32768 and 4.94 < y < 4.98])
        if len(ends) != 18 or not np.allclose(ends[2:-1:2] - ends[1:-1:2], .044, atol=.001):
            raise ValueError("Expected nine sacks with paired gathers")
        return ends[1:-1].reshape(-1, 2).mean(axis=1)
    raise ValueError("Missing cover 201")


def inspect(path, matrix, seams):
    with Image.open(path) as image:
        if image.size != (960, 540) or image.mode != "RGB":
            raise ValueError(f"Expected an original replay still at {path}")
        pixels = np.asarray(image)

    def sample(x, y, z):
        x, y, z = np.broadcast_arrays(x, y, z)
        a, b, _, w = matrix @ np.stack((x, y, z, np.ones_like(x))).reshape(4, -1)
        u, v = (1 + a / w) * 480, (1 - b / w) * 270
        if not np.all((w > 0) & (u >= 0) & (u < 960) & (v >= 0) & (v < 540)):
            raise ValueError(f"Missing middle wall at {path}")
        return pixels[v.astype(int), u.astype(int)].reshape(*x.shape, 3).astype(float)

    # Compare each pinch to the fabric on both sides, beyond its tucked end.
    z = np.linspace(115.20, 115.56, 17)
    offset = np.linspace(.125, .27, 8)
    pinch = sample(seams[:, None, None] + np.linspace(-.028, .028, 5)[:, None], 4.970, z)
    crest = sample(seams[:, None, None] + np.r_[-offset, offset][:, None], 5., z)
    luma = [.2126, .7152, .0722]
    delta = (crest @ luma).mean(axis=(1, 2)) - (pinch @ luma).mean(axis=(1, 2))
    visible = (delta >= 25).sum()
    # Losing the snow or darkening the entire wall must not pass.
    snow = (crest[..., 2] - crest[..., 0] > 9).mean()
    seam = (pinch[..., 2] - pinch[..., 0] > 9).mean()
    print(f"{path.name} contrast {delta.mean():.1f}, {visible}/8 folds, cool crest {snow:.1%}, gathers {seam:.1%}")
    return (visible >= 4 and delta.mean() >= 25 and snow >= .75 and
            snow - seam >= .20 and (crest @ luma).mean() >= 145)


def check(apk, trace, output):
    seams = gathers(apk)
    if trace.name == "yard-pass.bin":
        start, total, probes = 757, 360, {1, 135, 180, 255, 360}
    elif trace.name == "low-trail.bin":
        start, total, probes = 0, 330, {240, 270, 300}
    else:
        raise ValueError("Use a yard-pass.bin or low-trail.bin recording")
    failed = []
    with trace.open("rb") as tape:
        for frame in range(1, total + 1):
            tick, ex, ey, ez, yaw, pitch, _, _, people, count = read(tape, ">I7fII")
            if tick != start + frame or not 1 <= people <= 3 or not 1 <= count <= 128:
                raise ValueError(f"Invalid camera record at {frame}")
            keys = read(tape, f">{count}q")
            tape.seek(128 * 112, 1)
            for _ in range(people):
                tape.seek(read(tape, ">H")[0] + 69 * 64, 1)
            if frame in probes:
                matrix = camera((ex, ey, ez), yaw, pitch, 960 / 540)
                path = output.with_name(f"{output.stem}-{frame}.png")
                if 201 not in keys or not inspect(path, matrix, seams):
                    failed.append(frame)
        if tape.tell() != trace.stat().st_size:
            raise ValueError("Wrong trace size")
    if failed:
        raise ValueError(f"Lost the snow or gathered ends at frames {failed}")


if __name__ == "__main__":
    cli = ArgumentParser(description=__doc__)
    cli.add_argument("apk", type=Path)
    cli.add_argument("trace", type=Path)
    cli.add_argument("output", type=Path, help="Output path passed to night_replay, used to find its PNG stills")
    args = cli.parse_args()
    check(args.apk, args.trace, args.output)
