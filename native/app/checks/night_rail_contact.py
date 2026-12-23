"""Check the actual skinned soldier and weapon against the tank, cache and stair rails."""
import argparse
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile

import numpy as np

from night_assets import equipment_name, read


def rig(apk, name):
    stream = BytesIO(apk.read(f"assets/patrol/{name}.bin"))
    header, bones, n, k = read(stream, ">4sIII")
    if header != b"SDA1" or bones != 69 or not n or not k:
        raise ValueError(f"Unexpected rig for {name}")
    vertex = np.dtype([("p", "<3f"), ("rgba", "4u1"), ("ids", "4u1"), ("w", "<4u2")])
    rows = np.frombuffer(stream.read(n * 28), dtype=vertex)
    triangles = np.frombuffer(stream.read(k * 2), dtype="<u2").reshape(-1, 3)
    if stream.read(1) or triangles.max() >= n or not np.all(rows["w"].sum(axis=1) == 65535):
        raise ValueError(f"Invalid skin for {name}")
    local = np.c_[rows["p"], np.ones(n)]
    weights = rows["w"].astype(float) / 65535.

    # patrol.mat blends each joint's transformed bind position, in world metres.
    def pose(matrices):
        return np.einsum("vjkl,vl,vj->vk", matrices[rows["ids"], :3], local, weights)
    return pose, triangles


def obstacles(apk):
    stream = BytesIO(apk.read("assets/landscape/pehli.bin"))
    if stream.read(4) != b"SDN1":
        raise ValueError("Expected Pehli Raat")
    stream.seek(8991 * 4 + 512 * 704 + 768 * 1152, 1)
    parts = {}
    for _ in range(read(stream, ">I")[0]):
        key = read(stream, ">q6f")[0]
        n, k = read(stream, "<II")
        if key not in (-1, 208, 209):
            stream.seek(n * 20 + k * 2, 1)
            continue
        vertex = np.dtype([("p", "<3f"), ("rgba", "4u1"), ("uv", "<2u2")])
        rows = np.frombuffer(stream.read(n * 20), dtype=vertex)
        indices = np.frombuffer(stream.read(k * 2), dtype="<u2").reshape(-1, 3)
        faces = rows["p"][indices].astype(float)
        if key != -1:
            parts["tank" if key == 208 else "crate"] = faces
            continue
        # Isolate metal handrails and uprights from treads in the same batch.
        iron = np.abs(rows["uv"][:, 0].astype(float) / 65535 - .8) < .001
        for name, z in (("north", 97.49), ("south", 98.61)):
            near = (np.abs(faces[:, :, 2] - z) < .06) & (np.abs(faces[:, :, 0] - 87.6) < .7)
            rail = faces[(near & iron[indices]).all(axis=1)]
            if not len(rail) or np.ptp(rail[:, :, 1]) < 3.7 or not np.any(np.ptp(rail[:, :, 1], axis=1) > 2.8):
                raise ValueError(f"Missing {name} rail or upright")
            parts[name] = rail
    if set(parts) != {"tank", "crate", "north", "south"}:
        raise ValueError("Incomplete obstacle set")
    for part, triangles in parts.items():
        if not len(triangles) or not np.isfinite(triangles).all():
            raise ValueError(f"Invalid {part} geometry")
    return parts


def intersections(points, indices, bounds, fixed):
    # Cull disjoint object, triangle and triangle-pair boxes before testing faces.
    low, high = fixed.min(axis=1), fixed.max(axis=1)
    lo, hi = low.min(axis=0), high.max(axis=0)
    if (bounds[1] < lo).any() or (bounds[0] > hi).any():
        return 0
    moving = points[indices]
    moving = moving[((moving.max(axis=1) >= lo) & (moving.min(axis=1) <= hi)).all(axis=1)]
    left, right = np.nonzero(((moving.max(axis=1)[:, None] >= low) &
                             (moving.min(axis=1)[:, None] <= high)).all(axis=2))
    if not len(left):
        return 0
    a, b = moving[left], fixed[right]
    # Separating axes for two triangles. In-plane edge normals cover coplanar cases.
    ea, eb = a - np.roll(a, 1, axis=1), b - np.roll(b, 1, axis=1)
    na = np.cross(ea[:, 0], ea[:, 1])[:, None]
    nb = np.cross(eb[:, 0], eb[:, 1])[:, None]
    crosses = np.cross(ea[:, :, None], eb[:, None, :]).reshape(len(a), 9, 3)
    axes = np.concatenate([na, nb, crosses, np.cross(na, ea), np.cross(nb, eb)], axis=1)
    axes /= np.maximum(1e-15, np.linalg.norm(axes, axis=2))[:, :, None]
    pa, pb = a @ axes.transpose(0, 2, 1), b @ axes.transpose(0, 2, 1)
    separate = (pa.min(axis=1) > pb.max(axis=1)) | (pb.min(axis=1) > pa.max(axis=1))
    return int(np.sum(~separate.any(axis=1)))


def route(recording, legacy=False):
    # Preserve the original crossing and both neighbours. Moving the route to
    # hide the barrel strike would leave the underlying animation untested.
    poses = {25: (109.292, 119.179, .0), 250: (88.880, 98.085, .0),
             251: (88.740, 98.084, .0), 252: (88.600, 98.083, .0), 315: (87., 98.081, 3.)}
    with recording.open("rb") as tape:
        for frame in range(1, 346):
            number, *_, x, z, people, rise, count = read(tape, ">I7fIfI")
            if number != frame or not 1 <= people <= 3 or not 1 <= count <= 128 or not np.isfinite([x, z, rise]).all():
                raise ValueError(f"Bad frame {frame}")
            if frame in poses and not np.allclose([x, z, rise], poses[frame], atol=.001, rtol=0):
                raise ValueError(f"Changed path at frame {frame}: {x}, {z}, {rise}")
            shown = set(read(tape, f">{count}q"))
            if len(shown) != count or not {-1, 208, 209} <= shown or 10310 in shown:
                raise ValueError(f"Unexpected visible pieces at frame {frame}")
            tape.read(128 * 112)
            for actor in range(people):
                name = tape.read(read(tape, ">H")[0]).decode()
                pose = tape.read(69 * 64)
                if len(pose) != 69 * 64:
                    raise ValueError(f"Short palette at frame {frame}")
                if actor == 0:
                    weapon, pack = equipment_name(name)
                    player = pose
            if weapon != "insas" or not (pack == 1 or legacy and pack == 0):
                raise ValueError(f"Changed rifle or pack at frame {frame}")
            yield frame, (x, z, rise), player
        if tape.read(1):
            raise ValueError("Expected exactly 345 frames")


def joints(player):
    return np.frombuffer(player, dtype=">f4").astype(float).reshape(69, 4, 4).transpose(0, 2, 1)


def grip(pose):
    # Chest and both hands in Skeleton.kt. The relative transforms include
    # their fixed inverse bind, which is the same on both recordings.
    return np.linalg.inv(pose[[3, 9, 32]]) @ pose[-1]


def check(package, recording, reference):
    failures = []
    sweep = []
    turns = []
    original = list(route(reference, legacy=True)) if reference else None
    with ZipFile(package) as apk:
        parts = obstacles(apk)
        gear = {name: rig(apk, name) for name in ("soldier", "insas", "ruck1")}
        for frame, position, player in route(recording):
            matrices = joints(player)
            # Two seconds of real aim up to and including the shot. A forward
            # vector alone misses a snap about the axis of the barrel.
            if 195 <= frame <= 255:
                rotation = matrices[-1, :3, :3]
                if frame > 195:
                    cosine = (np.trace(last.T @ rotation) - 1) / 2
                    turns.append((np.degrees(np.arccos(np.clip(cosine, -1, 1))), frame))
                last = rotation
            if original:
                _, prior, palette = original[frame - 1]
                if prior != position:
                    raise ValueError(f"Changed route at frame {frame}")
                # PatrolPose writes the rigid gun transform as the final 4x4 matrix.
                if frame == 255 and palette[-64:] != player[-64:]:
                    raise ValueError("Live shot changed at frame 255")
                if 195 <= frame <= 255:
                    before = joints(palette)
                    if not np.allclose(matrices[-1, :3, 2], before[-1, :3, 2], atol=1e-6, rtol=0):
                        raise ValueError(f"Changed barrel direction at frame {frame}")
                    if not np.allclose(grip(matrices), grip(before), atol=.000025, rtol=0):
                        raise ValueError(f"Changed grip at frame {frame}")
            x, z, rise = position
            hits = []
            for name, (deform, triangles) in gear.items():
                points = deform(matrices)
                # Reject a disconnected or collapsed body or gun. Either can
                # otherwise pass a no-contact check with an empty silhouette.
                base = min(4., (142.5 - z) / 6.) + rise
                low, high = points.min(axis=0), points.max(axis=0)
                min_span = .22 if name == "ruck1" else .4
                if (not np.isfinite(points).all() or (high - low).max() < min_span or
                        np.abs(points - [x, base, z]).max() > 2.5):
                    raise ValueError(f"Invalid {name} pose at frame {frame}")
                for part, surface in parts.items():
                    pairs = intersections(points, triangles, (low, high), surface)
                    if pairs:
                        hits.append(f"{name}/{part}={pairs}")
                # Nine extra samples between adjacent recorded weapon poses.
                # This linear sweep supplements the actual 30 Hz animation.
                if name == "insas" and 245 <= frame <= 255:
                    if frame > 245:
                        for step in range(1, 10):
                            p = previous + (points - previous) * (step / 10)
                            bounds = p.min(axis=0), p.max(axis=0)
                            pairs = sum(intersections(p, triangles, bounds, parts[side])
                                        for side in ("north", "south"))
                            sweep.append((pairs, frame - 1 + step / 10))
                    previous = points
            if hits or 250 <= frame <= 252:
                print(f"frame {frame} x={x:.5f} z={z:.5f} " + (", ".join(hits) or "clear"))
            if hits:
                failures.append(frame)
    if original:
        print("All 345 positions and frame 255 gun transform match the reference")
        print("Barrel direction and both grips match through the approach")
    angle, frame = max(turns)
    print(f"Peak carry rotation over {len(turns)} ticks: {angle:.3f} degrees at frame {frame} (limit 12)")
    peak, where = max(sweep)
    print(f"Checked 345 poses, contacts on {len(failures)} frames")
    print(f"Rifle sweep: {sum(n > 0 for n, _ in sweep)}/{len(sweep)} samples in contact, "
          f"peak {peak} triangle pairs" + (f" at {where}" if peak else ""))
    return int(bool(failures or peak or angle > 12))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("recording", type=Path)
    parser.add_argument("--reference", type=Path, help="Original 345-frame tank-return.bin")
    args = parser.parse_args()
    raise SystemExit(check(args.apk, args.recording, args.reference))
