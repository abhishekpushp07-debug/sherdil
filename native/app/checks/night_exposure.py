"""Check posed body contacts in YardExposureTest's ducked patrol, including the original crossing."""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZipFile

import numpy as np

from night_assets import read
from night_rail_contact import intersections, rig


def contacts(points, triangles, other):
    # Subdivide one moving mesh. Each pair of overlapping boxes reaches one leaf.
    # Keep the exact two-triangle check shared with the stair rail regression.
    faces = points[triangles]
    low, high = faces.min(axis=1), faces.max(axis=1)
    centre = (low + high) * .5
    other_low, other_high = other.min(axis=1), other.max(axis=1)

    def count(ids, fixed):
        bounds = low[ids].min(axis=0), high[ids].max(axis=0)
        overlap = (other_high[fixed] >= bounds[0]) & (other_low[fixed] <= bounds[1])
        fixed = fixed[overlap.all(axis=1)]
        if not len(fixed):
            return 0
        if len(ids) <= 48:
            return intersections(points, triangles[ids], bounds, other[fixed])
        x = centre[ids]
        axis = np.ptp(x, axis=0).argmax()
        mid = len(ids) // 2
        split = ids[np.argpartition(x[:, axis], mid)]
        return count(split[:mid], fixed) + count(split[mid:], fixed)

    return count(np.arange(len(low)), np.arange(len(other)))


def records(trace):
    expected = {310, 315, *range(915, 946), *range(979, 992)}
    previous = 0
    with trace.open("rb") as tape:
        while tape.tell() < trace.stat().st_size:
            tick, *_, x, z, n, count = read(tape, ">I7fII")
            if not previous < tick <= 1800 or not 1 <= n <= 3 or not 1 <= count <= 128:
                raise ValueError(f"Invalid exposure record at tick {tick}")
            previous = tick
            expected.discard(tick)
            keys = set(read(tape, f">{count}q"))
            if 201 not in keys or not np.allclose([x, z], [84., 116.36], rtol=0, atol=.03):
                raise ValueError(f"Moved off the middle sandbags at tick {tick}")
            tape.seek(128 * 112, 1)
            actors = []
            for i in range(n):
                kit = tape.read(read(tape, ">H")[0]).decode()
                pose = np.frombuffer(tape.read(69 * 64), dtype=">f4").astype(float)
                if kit != ("insas" if not i else "pistol") or pose.size != 69 * 16 or not np.isfinite(pose).all():
                    raise ValueError(f"Invalid actor at tick {tick}")
                actors.append(pose.reshape(69, 4, 4).transpose(0, 2, 1))
            head = actors[0][5] @ [0., 1.555, .005, 1.]
            if (tick == 310 and (n != 3 or head[1] < 5.2)) or (tick >= 315 and not 4.65 <= head[1] <= 5.2):
                raise ValueError(f"Missing first shot or duck at tick {tick}")
            yield tick, actors
    if expected:
        raise ValueError(f"Missing contact controls at {sorted(expected)}")


def check(apk, trace):
    with ZipFile(apk) as package:
        player, faces = rig(package, "soldier")
        sentry, target = rig(package, "sentry")
    hits = {}
    nearby, samples = [0, 0], [0, 0]
    for tick, poses in records(trace):
        bodies = [player(poses[0]), *(sentry(pose) for pose in poses[1:])]
        for i, a in enumerate(bodies):
            for b in bodies[i + 1:]:
                # The player is first. The two sentries share the same index buffer.
                samples[i] += 1
                if np.linalg.norm(a.mean(axis=0) - b.mean(axis=0)) < 2.:
                    nearby[i] += 1
                if (a.min(axis=0) > b.max(axis=0)).any() or (b.min(axis=0) > a.max(axis=0)).any():
                    continue
                pairs = contacts(a, faces if i == 0 else target, b[target])
                if pairs:
                    label = "sentry pair" if i else "player and sentry"
                    hits.setdefault(label, {}).setdefault(tick, 0)
                    hits[label][tick] += pairs
    for i, label in enumerate(("player and sentry", "sentry pair")):
        print(f"{label}, {samples[i]} samples, {nearby[i]} within 2 m, {len(hits.get(label, {}))} contact ticks")
    if hits:
        raise ValueError(f"Intersecting body triangles by tick {hits}")
    if not all(nearby):
        raise ValueError("Missing a close encounter")


if __name__ == "__main__":
    cli = ArgumentParser(description=__doc__)
    cli.add_argument("apk", type=Path)
    cli.add_argument("trace", type=Path)
    args = cli.parse_args()
    check(args.apk, args.trace)
