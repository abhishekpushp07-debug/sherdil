"""Check a player's view of the stores after reaching the armoury on foot."""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZipFile

import moderngl as gl
import numpy as np
from PIL import Image

from chowki_orbit import camera, landscape
from night_assets import read
from night_replay import cloth, door_transform, render_leaf, rig_mesh

THRESHOLD = (205, 217, 219, 220, 221, 222, 225, 231, 242)
AISLE = (229, 230, 233, 234)
INSIDE = (212, 224, 232, 246, 253)


def window_light(view, image):
    """Measure the two panes and mullion on the boards by the west window."""
    def board(z):
        p = view @ np.array([51.35, 4.015, z, 1.])
        x, y = ((1 + p[:2] / p[3]) * np.array(image.shape[1::-1]) / 2).astype(int)
        if not (2 <= x < image.shape[1] - 2 and 2 <= y < image.shape[0] - 2):
            raise ValueError("The light probe is outside the screen")
        return image[y-2:y+3, x-2:x+3].mean(axis=(0, 1))

    left, bar, right, shade = map(board, (93.89, 94.15, 94.41, 95.70))
    print("West pane, bar, pane, shade", np.rint([left, bar, right, shade]).astype(int).tolist())
    for pane in (left, right):
        if pane[0] < max(bar[0], shade[0]) + 15 or pane[0] - pane[2] < 30 or pane[0] >= 245:
            raise ValueError("Lost the interrupted pool of window light")


def views(trace):
    with trace.open("rb") as f:
        if f.read(4) != b"SDS3":
            raise ValueError("Regenerate the doorway views with ArmouryPassageTest")
        for i, bearing in enumerate(THRESHOLD + AISLE + INSIDE, 1):
            frame, ex, ey, ez, yaw, pitch, x, z, count = read(f, ">I7fI")
            a, b = (54.3, 93.1) if bearing in THRESHOLD else (54.7, 95.6) if bearing in AISLE else (54., 96.2)
            if frame != i or yaw != bearing or not 1 <= count <= 3 or np.hypot(x - a, z - b) > .081:
                raise ValueError("Unexpected view or position")
            door = door_transform(f)
            keys = set(read(f, f">{read(f, '>I')[0]}q"))
            if not {-1, -3, 234, 236, 237, 238} <= keys or bearing not in THRESHOLD and not {235, 240} <= keys:
                raise ValueError("Missing armoury structure")
            shadow = f.read(128 * 112)
            poses = []
            for j in range(count):
                gun = f.read(read(f, ">H")[0]).decode()
                pose = np.frombuffer(f.read(69 * 64), ">f4").astype("f4")
                poses.append(("sentry" if j else "soldier", gun, pose))
            yield (ex, ey, ez), yaw, pitch, (x, z), door, keys, shadow, poses
        if f.read(1):
            raise ValueError("Extra views")


def inspect(apk, trace, out, fold=False):
    width, height = (864, 720) if fold else (960, 540)
    ctx, target, ground, maps, _, batches = landscape(apk, width, height, mission=True)
    # A writable colour attachment allows restoring the background without
    # touching scene depth between item probes.
    target = ctx.framebuffer([ctx.texture((width, height), 3)], ctx.depth_renderbuffer((width, height)))
    target.use()
    ground["evening"].value = 1.
    actors = cloth(ctx)
    with ZipFile(apk) as package:
        models = {Path(k).stem: rig_mesh(ctx, actors, package.read(k))
                  for k in package.namelist() if k.startswith("assets/patrol/") and k.endswith(".bin")}
    joints = ctx.texture((4, 69), 4, dtype="f4")
    joints.filter = (gl.NEAREST, gl.NEAREST)
    joints.use(len(maps))
    actors["materialParams_joints"].value = len(maps)
    out.mkdir(exist_ok=True, parents=True)

    def rgb():
        return np.frombuffer(target.read(components=3, alignment=1), np.uint8).reshape(-1, 3)

    required = (301, 302, 307, 303, 304)
    totals = []
    panels = []
    for eye, yaw, pitch, feet, door, shown, shadow, poses in views(trace):
        view = camera(eye, yaw, pitch, width / height)
        for program in (ground, actors):
            program["eye"].value = eye
            program["m"].write(np.ascontiguousarray(view.T, dtype="f4").tobytes())
        ground["boots"].value = feet
        maps["patrolShade"].write(shadow)
        target.clear(1, 0, 1, 1, depth=1)
        items = {}
        for box, vao, _, _, key in batches:
            if key and key not in shown:
                continue
            if key - 10000 in required:
                items[key - 10000] = vao
            elif key == 240:
                render_leaf(ground, vao, door)
            else:
                vao.render()
        for body, gun, pose in poses:
            joints.write(pose.tobytes())
            models[body].render()
            models[gun].render()
        # First let all five items write depth against the scene. Repaint each
        # in isolation against that depth to count only frontmost samples.
        background = rgb().copy()
        for key in required:
            items[key].render()
        full = rgb().copy()
        if yaw == (246 if fold else 232):
            window_light(view, full.reshape(height, width, 3))
        Image.frombytes("RGB", (width, height), full.tobytes(), "raw", "RGB", 0, -1).save(
            out / f"armoury-{round(yaw)}.png")
        ctx.depth_func = "<="
        depth = np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)
        inverse = np.linalg.inv(view)
        counts = []
        amber = []
        for key in required:
            target.color_attachments[0].write(background.tobytes())
            items[key].render()
            colour = rgb().astype(np.int16)
            samples, = np.where(np.abs(colour - background).max(axis=1) > 8)
            # Reconstruct world height to exclude contact shadows and floor
            # seams. The deck is at 4.015 m. Require 2 cm of relief.
            clip = np.stack([2 * (samples % width + .5) / width - 1,
                             2 * (samples // width + .5) / height - 1,
                             2 * depth[samples] - 1, np.ones(len(samples))])
            points = inverse @ clip
            body = samples[points[1] / points[3] > 4.035]
            counts.append(len(body))
            if key in (303, 304):
                red, green, blue = colour[body].T
                amber.append(int(((red > 120) & (red - blue > 60) & (green - blue > 34)).sum()))
        ctx.depth_func = "<"
        print(f"Bearing {yaw:.0f}", dict(zip(required, counts)), "amber", amber)
        totals.append(counts)
        panels.append(amber)
    # Screen area only, not a claim of recognition. Require the five
    # silhouettes together at two distinct doorway bearings, not the
    # union of isolated glimpses. Also inspect every item with all walls.
    cut = len(THRESHOLD)
    if sum(min(row) >= 200 and min(panel) >= 20 for row, panel in zip(totals[:cut], panels)) < 2:
        raise ValueError("No sustained view of the supplies from the door")
    if sum(min(row) >= 200 for row in totals[cut:]) < 2:
        raise ValueError("An item remained obscured from inside")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    for arg in ("apk", "trace", "output"):
        parser.add_argument(arg, type=Path)
    parser.add_argument("--fold", action="store_true", help="Use the open Fold projection at 864 by 720")
    args = parser.parse_args()
    inspect(args.apk, args.trace, args.output, args.fold)
