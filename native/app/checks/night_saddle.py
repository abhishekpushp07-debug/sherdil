"""N040.21. Check the two pre-attack views of the western saddle from WesternSaddleTest."""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZipFile

import moderngl as gl
import numpy as np
from PIL import Image

from chowki_orbit import camera, landscape
from night_assets import equipment_name, read
from night_replay import cloth, rig_mesh

WIDTH, HEIGHT = 960, 540
# Minimum visible columns and pixels from the more distant eastern trench.
LIMITS = {204: (170, 2000), 205: (90, 1200), 206: (18, 70)}


def observations(trace):
    with trace.open("rb") as tape:
        for frame, (name, east) in enumerate((("west", 74.), ("east", 95.)), 1):
            n, ex, ey, ez, yaw, pitch, x, z, people, rise, count = read(tape, ">I7fIfI")
            if n != frame or not 1 <= people <= 3 or not 1 <= count <= 128:
                raise ValueError(f"Invalid {name} recording header")
            if rise != 0 or not abs(x - east) <= .08 or not abs(z - 116.5) <= .08:
                raise ValueError(f"Expected the {name} trench, got {x}, {z}, {rise}")
            shown = set(read(tape, f">{count}q"))
            if len(shown) != count or not {-1, 204, 205, 206} <= shown:
                raise ValueError(f"Missing western ridge or fence in the {name} view")
            shadow = tape.read(128 * 112)
            actors = []
            for i in range(people):
                gun, pack = equipment_name(tape.read(read(tape, ">H")[0]).decode())
                if pack:
                    raise ValueError("Expected the original walk before the pack pickup")
                joints = np.frombuffer(tape.read(69 * 64), dtype=">f4")
                if len(joints) != 69 * 16 or not np.isfinite(joints).all():
                    raise ValueError(f"Invalid actor in the {name} view")
                actors.append(("sentry" if i else "soldier", gun, joints.astype("f4").tobytes()))
            yield name, (ex, ey, ez), yaw, pitch, (x, z), shown, shadow, actors
        if tape.read(1):
            raise ValueError("Expected exactly two views from WesternSaddleTest")


def inspect(name, matrix, render, output):
    depth, rgb = render()
    Image.fromarray(rgb).save(output / f"{name}.png")
    spans = {}
    for key, (columns, area) in LIMITS.items():
        # Omit just this batch and compare against the complete frame. Do not
        # count pixels hidden by the other wall, terrain, a guard or the player.
        behind, background = render(omit=key)
        y, x = np.where((depth < behind) & np.any(rgb != background, axis=2))
        if len(x) < area or len(np.unique(x)) < columns:
            raise ValueError(f"{name} batch {key} obscured, only {len(x)} pixels")
        if min(x.min(), WIDTH - 1 - x.max()) < 24 or min(y.min(), HEIGHT - 1 - y.max()) < 80:
            raise ValueError(f"{name} batch {key} at the edge of the frame")
        spans[key] = x.min(), x.max()
        delta = rgb[y, x].astype(float) - background[y, x]
        contrast = np.median(abs(delta @ [.2126, .7152, .0722]))
        print(f"{name} batch {key} visible={len(x)}px x={x.min()}..{x.max()} median luma change={contrast:.1f}")
        if contrast < 6:
            raise ValueError(f"Low contrast on {key} at {name}")
    left, right = spans[206]
    if abs(left - spans[205][1]) > 2 or abs(right - spans[204][0]) > 2:
        raise ValueError(f"Fence disconnected from the ridge at {name}")

    # Chowki7 shelf is at 4 m. Test the future scout and flare positions in
    # the actual depth buffer before the attack. No flare or actor is staged.
    for label, point, clear in (("standing", (3., 5.6, 118.), True), ("prone", (3., 4.3, 118.), False),
                                ("hiding", (3., 5.6, 113.), False), ("flare centre", (35., 4.1, 108.), True)):
        clip = matrix @ [*point, 1.]
        if clip[3] <= 0:
            raise ValueError(f"{label} behind camera at {name}")
        x, y, d = clip[:3] / clip[3]
        col, row = int((1 + x) * WIDTH / 2), int((1 - y) * HEIGHT / 2)
        if not 24 < col < WIDTH - 24 or not 80 < row < HEIGHT - 80:
            raise ValueError(f"{label} cropped at {name}")
        if label == "standing" and not left + 4 <= col <= right - 4:
            raise ValueError(f"Scout outside the notch at {name}")
        gap = depth[row, col] - (1 + d) / 2
        print(f"{name} {label} at {col},{row} depth clearance={gap:+.8f}")
        if (gap if clear else -gap) <= 1e-5:
            raise ValueError(f"Unexpected obstruction or leak at {name} for {label}")


def check(apk, trace, output):
    views = list(observations(trace))
    ctx, target, ground, maps, _, batches = landscape(apk, WIDTH, HEIGHT, mission=True)
    actors = cloth(ctx)
    with ZipFile(apk) as package:
        patrol = "assets/materials/patrol.filamat"
        if package.read(patrol) != (Path(__file__).resolve().parents[1] / "src/main" / patrol).read_bytes():
            raise ValueError("Use the matching patrol material and APK")
        models = {Path(path).stem: rig_mesh(ctx, actors, package.read(path)) for path in package.namelist()
                  if path.startswith("assets/patrol/") and path.endswith(".bin")}
    joints = ctx.texture((4, 69), 4, dtype="f4")
    joints.filter = (gl.NEAREST, gl.NEAREST)
    joints.use(len(maps))
    actors["materialParams_joints"].value = len(maps)
    ground["evening"].value = 1.
    ground["deckBoots"].value = (-500., -500.)
    output.mkdir(exist_ok=True, parents=True)
    for name, eye, yaw, pitch, boots, shown, shadow, poses in views:
        maps["patrolShade"].write(shadow)
        ground["boots"].value = boots
        matrix = camera(eye, yaw, pitch, WIDTH / HEIGHT)
        for shader in (ground, actors):
            shader["eye"].value = eye
            shader["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())
        planes = np.concatenate([matrix[3] + matrix[:3], matrix[3] - matrix[:3]])
        visible = []
        for box, mesh, _, _, key in batches:
            if key and key not in shown:
                continue
            if not np.any(planes[:, :3] @ box[:3] + planes[:, 3] + np.abs(planes[:, :3]) @ box[3:] < 0):
                visible.append((key, mesh))

        def render(omit=None):
            target.clear(1, 0, 1, 1, depth=1)
            for key, mesh in visible:
                if key != omit:
                    mesh.render()
            for body, gun, pose in poses:
                joints.write(pose)
                models[body].render()
                models[gun].render()
            depth = target.read(attachment=-1, components=1, dtype="f4")
            rgb = target.read(components=3, alignment=1)
            return (np.frombuffer(depth, np.float32).reshape(HEIGHT, WIDTH)[::-1],
                    np.frombuffer(rgb, np.uint8).reshape(HEIGHT, WIDTH, 3)[::-1])

        inspect(name, matrix, render, output)
    ctx.release()


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path, help="APK with matching valley and patrol materials")
    parser.add_argument("trace", type=Path, help="build/reports/saddle.bin produced by WesternSaddleTest")
    parser.add_argument("output", type=Path, help="Directory for west.png and east.png")
    args = parser.parse_args()
    check(args.apk, args.trace, args.output)
