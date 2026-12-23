"""Probe visible treads, basket and moving deck shadow in the recorded courtyard take."""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZipFile

import moderngl as gl
import numpy as np

from chowki_orbit import camera, landscape
from night_assets import read
from night_replay import cloth, rig_mesh


def climb(tape):
    with tape.open("rb") as f:
        for frame in range(1, 136):
            tick, ex, ey, ez, yaw, pitch, x, z, people, rise = read(f, ">I7fIf")
            if tick != frame or not 1 <= people <= 3:
                raise ValueError(f"Invalid ascent pose at {frame}")
            count, = read(f, ">I")
            visible = set(read(f, f">{count}q"))
            mask = f.read(128 * 112)
            patrol = []
            for _ in range(people):
                weapon = f.read(read(f, ">H")[0]).decode()
                palette = np.frombuffer(f.read(69 * 64), dtype=">f4").astype("f4")
                patrol.append((weapon, palette))
            if not {-1, -2} <= visible or len(visible) != count:
                raise ValueError(f"Missing stair or deck at {frame}")
            if rise > 0:
                yield frame, (ex, ey, ez), yaw, pitch, (x, z), rise, visible, patrol, mask
        if f.read(1):
            raise ValueError("Unexpected extra frame")


def check(apk, tape):
    w, h = 480, 270
    ctx, target, ground, maps, _, batches = landscape(apk, w, h, mission=True)
    ground["evening"].value = 1.
    ground["boots"].value = (-500., -500.)
    actors = cloth(ctx)
    with ZipFile(apk) as package:
        meshes = {Path(k).stem: rig_mesh(ctx, actors, package.read(k))
                  for k in package.namelist() if k.startswith("assets/patrol/") and k.endswith(".bin")}
    joints = ctx.texture((4, 69), 4, dtype="f4")
    joints.filter = (gl.NEAREST, gl.NEAREST)
    joints.use(len(maps))
    actors["materialParams_joints"].value = len(maps)
    pieces = {key: vao for _, vao, _, _, key in batches if key in {-1, -2, 230, 231, 232, 233}}

    def rgb():
        return np.frombuffer(target.read(components=3, alignment=1), np.uint8).reshape(-1, 3).astype(int)

    def positions(matrix):
        depth = np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)
        ids, = np.nonzero(depth < 1)
        clip = np.array([(ids % w + .5) * (2/w) - 1, (ids // w + .5) * (2/h) - 1,
                         depth[ids] * 2 - 1, np.ones(len(ids))])
        xyz = np.linalg.inv(matrix) @ clip
        return ids, xyz[:3] / xyz[3]

    def draw(visible, patrol):
        target.clear(depth=1)
        for key, vao in pieces.items():
            if key in visible:
                vao.render()
        for i, (weapon, palette) in enumerate(patrol):
            joints.write(palette.tobytes())
            meshes["sentry" if i else "soldier"].render()
            meshes[weapon].render()

    treads, signal, shadows = {}, [], []
    for frame, eye, yaw, pitch, boots, rise, visible, patrol, mask in climb(tape):
        matrix = camera(eye, yaw, pitch, w / h)
        for program in (ground, actors):
            program["eye"].value = eye
            program["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())
        maps["patrolShade"].write(mask)
        ground["deckBoots"].value = boots if rise == 3. else (-500., -500.)
        # Render both the deck and the stair with all nearby occluders. Recover
        # world coordinates at pixel centres after the actors and guns write depth.
        draw(visible, patrol)
        ids, (x, y, z) = positions(matrix)
        if rise < 3.:
            level = min(12, int((rise + 1e-5) * 4) + 1)
            board = (abs(x - (88.25 - .10 * level)) < .093) & (abs(z - 98.05) < .495)
            # The exposed ends of the tread extend past the silhouette.
            pixels = board & (abs(z - boots[1]) > .26) & (abs(y - (3.965 + level * .25)) < .038)
            treads[level] = max(treads.get(level, 0), int(pixels.sum()))
            continue
        basket = (np.hypot(x - 84., z - 95.) < .48) & (y > 7.04) & (y < 7.57)
        signal.append((int(basket.sum()), frame))
        if frame in (90, 105, 120, 135):
            # Remove just the animated mask. Contact shade on the deck stays intact.
            before = rgb()
            maps["patrolShade"].write(bytes(len(mask)))
            draw(visible, patrol)
            changed = (rgb()[ids] - before[ids]).max(axis=1) > 6
            if np.any(changed & (abs(y - 7.009) > .016)):
                raise ValueError(f"Shadow escaped the deck at {frame}")
            shadows.append((frame, int(changed.sum())))
    print("Clearest visible pixels per approaching tread", treads)
    print("Roof samples", len(signal), "least basket pixels", min(signal), "last", signal[-1])
    print("Moving shadow pixels on the deck", shadows)
    if set(treads) != set(range(1, 13)) or min(treads.values()) < 12:
        raise ValueError("A tread is obscured throughout its approach")
    if len(signal) < 45 or signal[-1][0] < 300 or min(signal)[0] < 30:
        raise ValueError("Lost sight of the signal")
    if len(shadows) != 4 or any(count < 40 for _, count in shadows):
        raise ValueError("Missing projected silhouette on the roof")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("tape", type=Path)
    args = parser.parse_args()
    check(args.apk, args.tape)
