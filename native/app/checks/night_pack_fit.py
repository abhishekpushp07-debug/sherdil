"""Check the equipped level 1 and fit the extra level 2 and 3 parts to those same poses."""
import argparse
from contextlib import nullcontext
from pathlib import Path
from zipfile import ZipFile

import numpy as np

from night_rail_contact import intersections, joints, rig, route


class Baked:
    """The same SDA1 parts before Android packaging."""
    def __init__(self, directory):
        self.directory = directory

    def read(self, path):
        return (self.directory / Path(path).name).read_bytes()


def body_regions(source, triangles):
    # Skeleton.kt and Palette.kt. The trunk and clavicles seat the webbing.
    # Split each triangle by the strongest total contribution of its vertices.
    arm_leg = [0] + [2] * 2 + [3] * 16 + [4] * 4
    helpers = [0] + [2] * 5 + [4] * 2
    regions = np.array([0] * 4 + [1] * 2 + arm_leg * 2 + helpers * 2)
    vertex = np.dtype([("point", "<3f"), ("colour", "4u1"), ("id", "4u1"), ("weight", "<4u2")])
    data = source.read("assets/patrol/soldier.bin")
    rows = np.frombuffer(data, vertex, count=int.from_bytes(data[8:12], "big"), offset=16)
    part = regions[rows["id"]]
    weights = np.stack([(rows["weight"] * (part == i)).sum(axis=1) for i in range(5)], axis=1)
    group = weights[triangles].sum(axis=1).argmax(axis=1)
    return {name: triangles[group == i] for i, name in enumerate(("back", "head", "sleeve", "hand", "leg"))}


def surface(triangles, rear):
    # Rays in chest axes through both yokes and the centre of the padded back.
    xy = np.array([[-.091, 1.397], [.091, 1.397], [0., 1.242]])
    a, b, c = triangles.transpose(1, 0, 2)
    e, g = b - a, c - a
    d = e[:, 0] * g[:, 1] - e[:, 1] * g[:, 0]
    d[abs(d) < 1e-10] = np.nan
    x, y = (xy[:, None] - a[:, :2]).transpose(2, 0, 1)
    u = (x * g[:, 1] - y * g[:, 0]) / d
    v = (y * e[:, 0] - x * e[:, 1]) / d
    inside = (u >= 0) & (v >= 0) & (u + v <= 1)
    z = a[:, 2] + u * e[:, 2] + v * g[:, 2]
    if rear:
        return np.where(inside, z, -np.inf).max(axis=1)
    return np.where(inside, z, np.inf).min(axis=1)


def contacts(points, indices, fixed):
    low, high = points.min(axis=0), points.max(axis=0)
    near = ((fixed.min(axis=1) <= high) & (fixed.max(axis=1) >= low)).all(axis=1)
    return intersections(points, indices, (low, high), fixed[near]) if near.any() else 0


def check(package, recording, legacy):
    with (nullcontext(Baked(package)) if package.is_dir() else ZipFile(package)) as source:
        soldier, triangles = rig(source, "soldier")
        groups = body_regions(source, triangles)
        gun, rifle = rig(source, "insas")
        packs = [rig(source, f"ruck{i}") for i in (1, 2, 3)]
    depths, failures = [], []
    take = route(recording, legacy=legacy)
    for frame, _, raw in take:
        # Skin in chest coordinates so the test follows the entire lean.
        pose = joints(raw)
        pose = np.linalg.inv(pose[3]) @ pose
        body = soldier(pose)
        parts = {name: body[faces] for name, faces in groups.items()}
        parts["rifle"] = gun(pose)[rifle]
        back = parts.pop("back")
        for level, (skin, faces) in enumerate(packs, 1):
            points = skin(pose)
            if level == 1:
                base = points[faces]
                depths.append(surface(back, True) - surface(base, False))
            elif not contacts(points, faces, base):
                failures.append(f"frame {frame} detached ruck{level}")
            for name, other in parts.items():
                pairs = contacts(points, faces, other)
                if pairs:
                    failures.append(f"frame {frame} ruck{level}/{name}={pairs}")
    mm = np.array(depths) * 1000.
    print(f"{len(mm)} poses, 3 levels. Left, right and centre overlap in mm "
          f"{mm.min(axis=0).round(2)} to {mm.max(axis=0).round(2)}")
    # Allow the underside to settle into the cloth by up to 2 cm.
    if not ((0 < mm) & (mm < 20)).all():
        failures.append("Detached or buried shoulder pads or back")
    for error in failures[:10]:
        print(error)
    return int(bool(failures))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("package", type=Path, help="APK or directory of baked patrol meshes")
    parser.add_argument("recording", type=Path, help="tank-return.bin")
    parser.add_argument("--legacy", action="store_true", help="Use a tape recorded before the pack field")
    args = parser.parse_args()
    raise SystemExit(check(args.package, args.recording, args.legacy))
