"""Check the western snow tongue in night_replay.py --bunker frame 90."""
import argparse
from math import cos, radians, sin, tan
from pathlib import Path

import numpy as np
from PIL import Image

from night_assets import read


def lens(trace):
    # NightRouteRecorder writes a variable number of visible IDs and poses.
    with trace.open("rb") as tape:
        for frame in range(1, 91):
            tick, ex, ey, ez, yaw, pitch, _, _, actors, count = read(tape, ">I7fII")
            if tick != frame or not 1 <= actors <= 3 or not 1 <= count <= 128:
                raise ValueError("Expected the bunker.bin route")
            tape.seek(8 * count + 128 * 112, 1)
            for _ in range(actors):
                tape.seek(read(tape, ">H")[0] + 69 * 64, 1)
        if tape.tell() > trace.stat().st_size:
            raise ValueError("Truncated frame 90")
    return ex, ey, ez, radians(yaw), radians(pitch)


def probes(trace):
    # Match the landscape ChaseCamera projection. On the level northern
    # terrace the clearing is at y=4. Sample at 1 m across, 2 m along.
    ex, ey, ez, yaw, pitch = lens(trace)
    x, z = np.meshgrid(np.arange(32, 51), np.arange(16, 49, 2))
    along = (x - ex) * sin(yaw) - (z - ez) * cos(yaw)
    depth = along * cos(pitch) + (4 - ey) * sin(pitch)
    scale = (270 / tan(radians(23))) / depth
    u = np.rint(480 + ((x - ex) * cos(yaw) + (z - ez) * sin(yaw)) * scale).astype(int)
    v = np.rint(270 - ((4 - ey) * cos(pitch) - along * sin(pitch)) * scale).astype(int)
    if (depth <= 0).any() or u.min() < 0 or u.max() >= 960 or v.min() < 0 or v.max() >= 540:
        raise ValueError("Western terrace left the frame")
    return x, u, v


def inspect(path, grid):
    x, u, v = grid
    with Image.open(path) as image:
        if image.format != "PNG" or image.size != (960, 540):
            raise ValueError("Expected the unscaled 960x540 frame 90 PNG")
        y = np.asarray(image.convert("RGB"))[v, u] @ np.array([.2126, .7152, .0722])
    low, high = np.percentile(y, [10, 90], axis=1)
    span = high - low
    # A straight bright stripe or an isolated white pixel cannot pass both tests.
    visible = span >= 20
    weights = np.maximum(y[visible] - (low[visible, None] + high[visible, None]) * .5, 0)
    centres = (weights * x[visible]).sum(axis=1) / weights.sum(axis=1)
    bend = np.ptp(centres) if len(centres) else 0.
    # At z=44,46,48 just three pixel rows resolve both banks before the
    # armoury overlaps the western one. Compare the dimmer bank to the gap.
    def strip(left):
        return np.median(y[-3:, (left <= x[0]) & (x[0] <= left + 2)], axis=1)

    channel = np.minimum(strip(36), strip(46)) - strip(40)
    print(f"{path.name} | {np.unique(v).size} pixel rows | median p90-p10 {np.median(span):.2f}/255 | "
          f"{visible.sum()}/{len(span)} sections >=20 | bright centre range {bend:.2f} m | "
          f"bar minus gap {channel.round(1).tolist()}/255")
    # Foreshortening puts several cross-sections on the same image row.
    # Require evidence on a majority of actual rows as well as world samples.
    rows = v[:, v.shape[1] // 2]
    return (visible.sum() >= 9 and np.unique(rows[visible]).size > np.unique(rows).size / 2
            and bend >= 4. and np.unique(rows[-3:][channel >= 20]).size >= 2)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("frame", type=Path)
    parser.add_argument("tape", type=Path)
    parser.add_argument("--baseline", type=Path)
    args = parser.parse_args()
    grid = probes(args.tape)
    if args.baseline:
        inspect(args.baseline, grid)
    if not inspect(args.frame, grid):
        raise SystemExit("Check western drift contrast, meander and split bars")
