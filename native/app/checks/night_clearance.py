"""Compare posed soldier depth against the buildings along either recorded approach."""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZipFile

import moderngl as gl
import numpy as np

from chowki_orbit import camera, landscape
from night_assets import read
from night_replay import cloth, door_transform, render_leaf, rig_mesh


def snapshots(path, armoury):
    with path.open("rb") as tape:
        if armoury and tape.read(4) != b"SDH1":
            raise ValueError("Expected the hinged armoury take")
        previous = 0.
        gaps = []
        for frame in range(1, 361 if armoury else 421):
            tick, ex, ey, ez, yaw, pitch, x, z, people = read(tape, ">I7fI")
            assert tick == frame and 1 <= people <= 3
            door = door_transform(tape) if armoury else None
            count, = read(tape, ">I")
            assert 1 <= count <= 128
            shown = set(read(tape, f">{count}q"))
            if armoury:
                if not {-3, -1, 203, 240} <= shown:
                    raise ValueError(f"Lost roof, bank or door state at frame {tick}")
                if tick >= 255 and not set(range(234, 239)) <= shown:
                    raise ValueError(f"A wall disappeared during the interior turn at {tick}")
                rot = door[:3, :3]
                anchor = np.array([55.27, 4., 92.25, 1.])
                if not (np.allclose(door @ anchor, anchor, atol=2e-5, rtol=0) and
                        np.allclose(rot.T @ rot, np.eye(3), atol=1e-6) and np.linalg.det(rot) > .99999):
                    raise ValueError(f"Moving hinge or deformed panel at {tick}")
                angle = np.degrees(np.arctan2(rot[0, 2], rot[0, 0]))
                if not (0 <= angle - previous <= 32 and (tick < 199) == (angle == 0.) and
                        (tick >= 210) == (angle >= 179.99)):
                    raise ValueError(f"Wrong hinge motion at {tick}: {previous} to {angle}")
                previous = angle
                # Measure the swept timber and hardware envelope in local space.
                local = rot.T @ (np.array([x, 4., z]) - door[:3, 3])
                dx = max(0., abs(local[0] - 54.3) - .79)
                dz = max(0., abs(local[2] - 92.15) - .065)
                gaps.append((np.hypot(dx, dz) - .35, tick))
            else:
                assert {-2, -1, 230, 231, 232, 233} <= shown
            tape.read(128 * 112)
            for i in range(people):
                tape.read(read(tape, ">H")[0])
                raw = tape.read(69 * 64)
                if not i:
                    bones = np.frombuffer(raw, dtype=">f4").astype("f4").tobytes()
            if armoury or 244 <= tick <= 411:
                yield frame, (ex, ey, ez), yaw, pitch, (x, z), bones, shown, door
        assert not tape.read(1)
        if gaps:
            gap, frame = min(gaps)
            print(f"Closest panel to body clearance {gap:.3f} m on frame {frame}")
            if gap < -.0001:
                raise ValueError("Door crosses the player cylinder")


def check(apk, tape, armoury=False):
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
    walls = range(234, 239) if armoury else range(230, 234)
    nearby = (-1, -3, 203, 240) if armoury else (-1, -2)

    def depth():
        return np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)

    blocked = []
    solid = []
    for tick, eye, yaw, pitch, feet, bones, shown, door in snapshots(tape, armoury):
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
        for key in walls:
            if key in shown:
                pieces[key].render()
        solid.append((int(np.sum(depth() < 1.)), tick))
        for key in nearby:
            if key == 240:
                render_leaf(ground, pieces[key], door)
            elif key in shown:
                pieces[key].render()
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
    parser.add_argument("--armoury", action="store_true", help="Probe the 360-frame snowbank and room recording")
    args = parser.parse_args()
    check(args.apk, args.tape, args.armoury)
