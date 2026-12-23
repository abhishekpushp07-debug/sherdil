"""Check sentry contrast and trench occlusion on the recorded LowTrailTest climb."""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZipFile

import moderngl as gl
import numpy as np

from chowki_orbit import camera, landscape
from night_assets import read
from night_replay import cloth, draw_kit, rig_mesh

W, H = 960, 540
# Through cover, over the lip, against the hut and soil, then one and no sentries.
SAMPLES = {30: 1, 180: 1, 210: 1, 240: 2, 254: 2, 255: 2, 270: 2, 285: 2,
           300: 2, 308: 2, 315: 1, 330: 0}


def route(trace):
    with trace.open("rb") as tape:
        for frame in range(1, 331):
            tick, ex, ey, ez, yaw, pitch, x, z, actors, count = read(tape, ">I7fII")
            if tick != frame or not 1 <= actors <= 3 or not 1 <= count <= 128:
                raise ValueError(f"Unexpected LowTrailTest header at {frame}")
            shown = set(read(tape, f">{count}q"))
            shade = tape.read(128 * 112)
            poses = []
            for _ in range(actors):
                kit = tape.read(read(tape, ">H")[0]).decode()
                pose = np.frombuffer(tape.read(69 * 64), dtype=">f4")
                if pose.size != 69 * 16 or not np.isfinite(pose).all():
                    raise ValueError(f"Invalid actor palette at {frame}")
                poses.append((kit, pose.astype("f4").tobytes()))
            if frame in SAMPLES:
                if actors != 1 + SAMPLES[frame] or not {-1, 200, 201, 202, 203} <= shown:
                    raise ValueError(f"Unexpected guard count or missing cover at {frame}")
                yield frame, (ex, ey, ez), yaw, pitch, (x, z), shown, shade, poses
        if tape.read(1):
            raise ValueError("Extra frames after the low trail")


def sample(frame, index, view, before, after):
    depth, rgb = after
    y, x = np.nonzero(depth < before[0])
    # Invert only surviving samples. Both sentries occupy the four-metre yard.
    clip = np.stack((2 * (x + .5) / W - 1, 2 * (y + .5) / H - 1,
                     2 * depth[y, x] - 1, np.ones_like(x)))
    world = np.linalg.solve(view, clip)
    height = world[1] / world[3] - 4.
    torso = (height >= 1.02) & (height <= 1.48)
    legs = (height >= .20) & (height <= .85)
    if torso.sum() < 25 or (legs.any() if frame <= 210 else legs.sum() < 10):
        raise ValueError(f"Changed trench visibility at {frame} for sentry {index}")
    delta = abs((rgb[y, x].astype(float) - before[1][y, x]) @ [.2126, .7152, .0722])
    contrast, fraction = np.median(delta[torso]), np.mean(delta > 24.)
    print(f"{frame} guard {index} | {len(x)} visible px, {torso.sum()} torso, {legs.sum()} leg "
          f"| median torso delta {contrast:.1f}/255, {fraction:.0%} over 24")
    if contrast < 20. or fraction < .40:
        raise ValueError(f"Low sentry contrast at {frame} for sentry {index}")


def check(apk, trace):
    ctx, target, ground, maps, _, batches = landscape(apk, W, H, mission=True)

    def snapshot():
        depth = np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)
        rgb = np.frombuffer(target.read(components=3, alignment=1), np.uint8)
        return depth.reshape(H, W), rgb.reshape(H, W, 3)

    try:
        actors = cloth(ctx)
        with ZipFile(apk) as package:
            path = "assets/materials/patrol.filamat"
            if package.read(path) != (Path(__file__).resolve().parents[1] / "src/main" / path).read_bytes():
                raise ValueError("Use matching APK and patrol material revisions")
            models = {Path(p).stem: rig_mesh(ctx, actors, package.read(p)) for p in package.namelist()
                      if p.startswith("assets/patrol/") and p.endswith(".bin")}
        joints = ctx.texture((4, 69), 4, dtype="f4")
        joints.filter = (gl.NEAREST, gl.NEAREST)
        joints.use(len(maps))
        actors["materialParams_joints"].value = len(maps)
        ground["evening"].value = 1.
        ground["deckBoots"].value = (-500., -500.)
        for frame, eye, yaw, pitch, boots, shown, shade, poses in route(trace):
            view = camera(eye, yaw, pitch, W / H)
            for shader in (ground, actors):
                shader["eye"].value = eye
                shader["m"].write(np.ascontiguousarray(view.T, dtype="f4").tobytes())
            maps["patrolShade"].write(shade)
            ground["boots"].value = boots
            target.clear(1, 0, 1, 1, depth=1)
            for _, mesh, _, _, key in batches:
                if not key or key in shown:
                    mesh.render()
            for i, (kit, pose) in enumerate(poses):
                joints.write(pose)
                draw_kit(models, kit, sentry=i > 0)
                current = snapshot()
                if i:
                    sample(frame, i, view, previous, current)
                previous = current
    finally:
        ctx.release()


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("trace", type=Path)
    args = parser.parse_args()
    check(args.apk, args.trace)
