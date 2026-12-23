"""Compare actual posed soldier depth against signal walls, lamps, stair and slab."""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZipFile

import moderngl as gl
import numpy as np

from chowki_orbit import camera, landscape
from night_assets import read
from night_replay import cloth, rig_mesh


def snapshots(path):
    with path.open("rb") as tape:
        for frame in range(1, 421):
            tick, ex, ey, ez, yaw, pitch, x, z, people = read(tape, ">I7fI")
            assert tick == frame and 1 <= people <= 3
            count, = read(tape, ">I")
            assert 1 <= count <= 128
            shown = set(read(tape, f">{count}q"))
            assert {-2, -1, 230, 231, 232, 233} <= shown
            tape.read(128 * 112)
            for i in range(people):
                tape.read(read(tape, ">H")[0])
                raw = tape.read(69 * 64)
                if not i:
                    bones = np.frombuffer(raw, dtype=">f4").astype("f4").tobytes()
            if 244 <= tick <= 411:
                yield frame, (ex, ey, ez), yaw, pitch, (x, z), bones
        assert not tape.read(1)


def check(apk, tape):
    width, height = 384, 216
    ctx, target, ground, textures, _, batches = landscape(apk, width, height, mission=True)
    ground["evening"].value = 1.
    actors = cloth(ctx)
    with ZipFile(apk) as package:
        body = rig_mesh(ctx, actors, package.read("assets/patrol/soldier.bin"))
    joints = ctx.texture((4, 69), 4, dtype="f4")
    joints.filter = (gl.NEAREST, gl.NEAREST)
    joints.use(len(textures))
    actors["materialParams_joints"].value = len(textures)
    pieces = {key: vao for _, vao, _, _, key in batches if key}
    walls = [pieces[key] for key in (230, 231, 232, 233)]

    def depth():
        return np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)

    blocked = []
    solid = []
    for tick, eye, yaw, pitch, feet, bones in snapshots(tape):
        matrix = camera(eye, yaw, pitch, width / height)
        for program in (ground, actors):
            program["eye"].value = eye
            program["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())
        joints.write(bones)
        target.clear(depth=1)
        body.render()
        soldier = depth()
        visible = soldier < 1.
        if visible.sum() < 240:
            raise ValueError(f"No clear reference pose on frame {tick}")
        target.clear(depth=1)
        ground["boots"].value = feet
        for wall in walls:
            wall.render()
        solid.append((int(np.sum(depth() < 1.)), tick))
        pieces[-1].render()
        pieces[-2].render()
        # Compare the body, not the muzzle or its weapons. Ignore the last
        # few mm of depth precision where the boots touch the floorboards.
        blocked.append((float(np.mean((soldier - depth())[visible] > .00015)), tick))
    loss, where = max(blocked)
    print(f"Frames {len(blocked)}, peak hidden body {loss:.2%} at {where}, "
          f"least wall coverage {min(solid)} (pixels, tick)")
    if min(solid)[0] < 1500 or loss > .05:
        raise ValueError("Check wall presence and foreground obstruction")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("tape", type=Path)
    args = parser.parse_args()
    check(args.apk, args.tape)
