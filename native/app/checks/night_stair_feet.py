"""Sweep the actual boots across the first and last signal boards on both routes."""
import argparse
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile

import numpy as np

from night_assets import read
from night_pack_fit import contacts
from night_rail_contact import joints, rig


# Skeleton.kt and Palette.kt. Exclude only each thigh, shin, foot, toe,
# and the corresponding hip and knee helpers. Keep the pelvis and rifle.
NON_LEG = np.r_[0:25, 29:48, 52:58, 60:66, 68]


def boards(apk):
    data = BytesIO(apk.read("assets/landscape/pehli.bin"))
    if data.read(4) != b"SDN1":
        raise ValueError("Expected Pehli Raat")
    data.seek(8991 * 4 + 512 * 704 + 768 * 1152, 1)
    for _ in range(read(data, ">I")[0]):
        key = read(data, ">q6f")[0]
        n, k = read(data, "<II")
        if key != -1:
            data.seek(n * 20 + k * 2, 1)
            continue
        vertex = np.dtype([("point", "<3f"), ("colour", "4u1"), ("uv", "<2u2")])
        rows = np.frombuffer(data.read(n * 20), vertex)
        faces = np.frombuffer(data.read(k * 2), "<u2").reshape(-1, 3)
        tread = np.abs(rows["uv"][:, 0] / 65535. - .9) < .001
        wood = rows["point"][faces[tread[faces].all(axis=1)]].astype(float)
        if len(wood) != 144 or not np.isclose(wood[:, :, 1].max(), 7.):
            raise ValueError("Missing signal treads")
        # Allow sole contact within the rig's 8 mm tolerance on a 70 mm board.
        y = wood[:, :, 1]
        y += np.where(abs(y * 4 - np.rint(y * 4)) < .001, -.008, .003)
        return wood
    raise ValueError("No stairs")


def boots(apk):
    skin, faces = rig(apk, "soldier")
    data = apk.read("assets/patrol/soldier.bin")
    points = np.frombuffer(data, np.dtype([("p", "<3f"), ("other", "16u1")]),
                           count=int.from_bytes(data[8:12], "big"), offset=16)["p"]
    soles = []
    for sign in (-1, 1):
        mask = (points[:, 0] * sign > 0) & (points[:, 1] < .105)
        ids, local = np.unique(faces[mask[faces].all(axis=1)], return_inverse=True)
        if len(ids) < 100 or np.ptp(points[ids, 2]) < .25:
            raise ValueError("Missing boot geometry")
        soles.append((ids, local.reshape(-1, 3)))
    return skin, soles


def poses(path, count):
    with path.open("rb") as tape:
        for frame in range(1, count + 1):
            number, *_, x, z, people, rise, visible = read(tape, ">I7fIfI")
            if frame != number or not 1 <= people <= 3 or not 1 <= visible <= 128:
                raise ValueError(f"Invalid trace at {frame}")
            tape.seek(visible * 8 + 128 * 112, 1)
            for i in range(people):
                gear = tape.read(read(tape, ">H")[0])
                raw = tape.read(69 * 64)
                if i == 0:
                    yield (x, z, rise, gear), joints(raw)
        if tape.read():
            raise ValueError("Long trace")


def check(body, wood, current, reference, count, intervals):
    skin, soles = body
    hits, landing, ground, leading, slide = [], [], [], [], []
    for frame, ((state, pose), (before, old)) in enumerate(zip(poses(current, count), poses(reference, count)), 1):
        start = next((a for a, b in intervals if a <= frame <= b), None)
        if before != state or not np.array_equal(pose[NON_LEG], old[NON_LEG]):
            raise ValueError(f"Changed path, equipment or non-leg joint at {frame}")
        if start is None:
            if not np.array_equal(pose, old):
                raise ValueError(f"Changed gait outside the stair transitions at {frame}")
            continue
        points = skin(pose)
        pair = [points[ids] for ids, _ in soles]
        x, _, rise, _ = state
        if not np.isfinite(points).all() or abs(points[:, 0] - x).max() > 2.0:
            raise ValueError(f"Invalid body at {frame}")
        if rise >= 2.75:
            landing.append(pair[1][:, 1].min() - 7.)
        if rise == 0 and 88.21 < x < 88.86:
            # On the last 30 cm the left foot must take weight on the first
            # board. Test that boot explicitly before releasing the right.
            left, right = pair
            if x > 88.50:
                ground.append(right[:, 1].min() - 4.)
            else:
                first = (left[:, 0] >= 88.06) & (left[:, 0] <= 88.24)
                leading.append(left[first, 1].min(initial=np.inf) - 4.25)
            # Compare the same tread lugs only while touching on both ticks.
            planted = (previous[1][:, 1] <= 4.01) & (right[:, 1] <= 4.01)
            delta = (right - previous[1])[planted][:, [0, 2]]
            slide.append(np.linalg.norm(delta, axis=1).max(initial=0.))
        if frame != start:
            for foot, (_, faces) in enumerate(soles):
                for step in range(1, 11):
                    p = previous[foot] + (pair[foot] - previous[foot]) * (step / 10)
                    if p[:, 1].min() < 3.992 or contacts(p, faces, wood):
                        hits.append(frame - 1 + step / 10)
        previous = pair
    top, bottom = np.max(np.abs(landing)), np.max(np.abs(ground))
    lead = np.max(np.abs(leading))
    print(f"{current.name} maximum support gaps in mm, ground {1000 * bottom:.1f}, "
          f"first board {1000 * lead:.1f}, landing {1000 * top:.1f}, "
          f"slip {1000 * max(slide):.1f}, {len(hits)} boot strikes")
    return bool(hits or top > .008 or bottom > .02 or lead > .02 or max(slide) > .03)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("ascent", type=Path)
    parser.add_argument("loaded", type=Path)
    parser.add_argument("--reference", type=Path, nargs=2, required=True, metavar=("ASCENT", "LOADED"))
    args = parser.parse_args()
    with ZipFile(args.apk) as package:
        body, wood = boots(package), boards(package)
    a = check(body, wood, args.ascent, args.reference[0], 135, ((10, 21), (69, 76)))
    b = check(body, wood, args.loaded, args.reference[1], 345, ((250, 260), (308, 316)))
    raise SystemExit(int(a or b))
