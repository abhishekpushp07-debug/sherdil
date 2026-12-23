"""N040.20. Verify both sides of the closed gate on WesternFenceTest's 12-second walk."""
from argparse import ArgumentParser
import json
from pathlib import Path
import subprocess
from zipfile import ZipFile

import moderngl as gl
import numpy as np
from PIL import Image

from chowki_orbit import camera, landscape
from night_assets import read
from night_replay import cloth, draw_kit, replay, rig_mesh

WIDTH, HEIGHT = 960, 540
FRAMES = 360


def route(trace):
    movement = []
    with trace.open("rb") as tape:
        for frame in range(1, FRAMES + 1):
            n, ex, ey, ez, yaw, pitch, x, z, people, count = read(tape, ">I7fII")
            if frame != n or not 1 <= people <= 3 or not 1 <= count <= 128:
                raise ValueError(f"Bad frame header at {frame}")
            shown = set(read(tape, f">{count}q"))
            if len(shown) != count or not {-1, 204, 205, 206} <= shown:
                raise ValueError(f"Wall or fence cut away at {frame}")
            shade = tape.read(128 * 112)
            actors = []
            for _ in range(people):
                gun = tape.read(read(tape, ">H")[0]).decode()
                pose = np.frombuffer(tape.read(69 * 64), dtype=">f4")
                if pose.size != 69 * 16 or not np.isfinite(pose).all():
                    raise ValueError(f"Bad actor palette at {frame}")
                actors.append((gun, pose.astype("f4").tobytes()))
            movement.append((x, z, ex, ey, ez, yaw, pitch))
            if frame in (1, 25, 180, 335, FRAMES):
                yield frame, (ex, ey, ez), yaw, pitch, (x, z), shown, shade, actors
        if tape.read(1):
            raise ValueError("Unexpected frames after the walk")
    path = np.array(movement)
    if not np.isfinite(path).all():
        raise ValueError("Non-finite camera or body position")
    for stop, east in ((path[:25], 2.5), (path[334:], 10.1)):
        if not np.allclose(stop[:, :2], [east, 120.2], rtol=0, atol=.08):
            raise ValueError(f"Missing stationary observation at {east}")
    crossing = path[(path[:, 0] > 4.65) & (path[:, 0] < 6.85)]
    if not len(crossing) or crossing[:, 1].min() < 136.35:
        raise ValueError("The route must pass south of the wall")
    step = np.diff(path, axis=0)
    walk = np.linalg.norm(step[:, :2], axis=1).max()
    eye = np.linalg.norm(step[:, 2:5], axis=1).max()
    turn = np.abs((step[:, 5] + 180) % 360 - 180).max()
    print(f"Peak step {walk:.4f} m, camera travel {eye:.4f} m, yaw change {turn:.3f} degrees")
    if walk > .141 or eye > .4 or turn > 2 or np.abs(step[:, 6]).max() > 1:
        raise ValueError("Sudden move or camera jump")


def inspect(frame, matrix, visible):
    # NightPosts: eight uprights set into the sloping grade, with crossbars
    # on the inside face. Sample wood between the rails at three heights.
    def samples(z, above):
        ground = min(4., (142.5 - z) / 6.)
        clip = matrix @ [5.7, ground + above, z, 1.]
        if clip[3] <= 0:
            raise ValueError(f"Gate behind camera at {frame}")
        x, y = clip[:2] / clip[3]
        col, row = int((1 + x) * WIDTH / 2), int((1 - y) * HEIGHT / 2)
        if not 2 <= col < WIDTH - 2 or not 2 <= row < HEIGHT - 2:
            raise ValueError(f"Gate out of frame at {frame}")
        return visible[row-2:row+3, col-2:col+3].sum()

    upright = min(samples(z, h) for z in np.linspace(116.64, 119.36, 8) for h in (.10, .45, .88))
    # A solid replacement board would satisfy all the timber probes.
    gap = max(samples(116.64 + (i + .5) * 2.72 / 7, .45) for i in range(7))
    bars = [sum(samples(z, h) > 10 for z in np.linspace(116.67, 119.33, 40)) for h in (.22, .73)]
    print(f"Frame {frame}: {visible.sum()} pixels, post minimum {upright}/25, gap maximum {gap}/25, "
          f"rails {bars[0]}/40 {bars[1]}/40")
    if visible.sum() < 4000 or upright < 19 or gap > 4 or min(bars) < 36:
        raise ValueError(f"Obscured, filled or missing fence at {frame}")


def inspect_stone(frame, matrix, pixels):
    # Rectify the sloping face into world metres. Sample beyond the actor on
    # both approaches. During the turn only the south end is visible.
    def sample(x, y, z):
        x, y, z = np.broadcast_arrays(x, y, z)
        a, b, _, w = matrix @ np.stack((x, y, z, np.ones_like(x))).reshape(4, -1)
        u = np.floor((1 + a / w) * WIDTH / 2).astype(int)
        v = np.floor((1 - b / w) * HEIGHT / 2).astype(int)
        if np.any((w <= 0) | (u < 0) | (u >= WIDTH) | (v < 0) | (v >= HEIGHT)):
            raise ValueError(f"Stone wall left the camera at {frame}")
        return pixels[v, u].reshape(*x.shape, 3).astype(float)

    luma = [.2126, .7152, .0722]
    if frame == 180:
        end = sample(np.arange(5.10, 6.08, .02), np.arange(1.92, 2.85, .02)[:, None], 136.)
        low, high = np.percentile(end @ luma, [10, 90])
        print(f"South end stone contrast {high - low:.1f}")
        if high - low < 20:
            raise ValueError("Bare backing shows at the south end")
        return
    x = 4.988 if frame == 1 else 6.512
    z = np.arange(122.5, 130., .02)
    foot = sample(x, (142.5 - z) / 6 + np.arange(.08, .22, .02)[:, None], z)
    warmth = np.median(foot[..., 0] - foot[..., 2])
    face = sample(x, np.arange(3.75, 3.97, .02)[:, None], z) @ luma
    # Remove broad changes in illumination and look for repeated joints at
    # offsets from 1.70 to 4.30 m, including the old scan period of 2.33 m.
    detail = face[:, 7:-7] - .5 * (face[:, :-14] + face[:, 14:])
    if detail.std() < 4:
        raise ValueError(f"Lost stone detail at {frame}")
    peak = max(np.corrcoef(detail[:, i:].ravel(), detail[:, :-i].ravel())[0, 1]
               for i in range(85, 216))
    print(f"Frame {frame} masonry peak correlation {peak:.3f}, soil red minus blue {warmth:.1f}")
    if not peak < .50 or warmth < -7 or np.median(foot @ luma) > .84 * np.median(face):
        raise ValueError(f"Repeating stone or missing damp foundation at {frame}")


def views(apk, trace, output):
    shots = list(route(trace))
    ctx, target, ground, maps, _, batches = landscape(apk, WIDTH, HEIGHT, mission=True)
    actors = cloth(ctx)
    with ZipFile(apk) as package:
        patrol = "assets/materials/patrol.filamat"
        if package.read(patrol) != (Path(__file__).resolve().parents[1] / "src/main" / patrol).read_bytes():
            raise ValueError("Use the matching patrol material and APK")
        models = {Path(name).stem: rig_mesh(ctx, actors, package.read(name)) for name in package.namelist()
                  if name.startswith("assets/patrol/") and name.endswith(".bin")}
    joints = ctx.texture((4, 69), 4, dtype="f4")
    joints.filter = (gl.NEAREST, gl.NEAREST)
    joints.use(len(maps))
    actors["materialParams_joints"].value = len(maps)
    ground["evening"].value = 1.
    ground["deckBoots"].value = (-500., -500.)
    output.mkdir(parents=True, exist_ok=True)
    fence, = (mesh for _, mesh, _, _, key in batches if key == 206)
    for n, eye, yaw, pitch, boots, shown, shadow, poses in shots:
        matrix = camera(eye, yaw, pitch, WIDTH / HEIGHT)
        for shader in (ground, actors):
            shader["eye"].value = eye
            shader["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())
        maps["patrolShade"].write(shadow)
        ground["boots"].value = boots
        target.clear(1, 0, 1, 1, depth=1)
        for _, mesh, _, _, key in batches:
            if key != 206 and (not key or key in shown):
                mesh.render()
        for i, (kit, pose) in enumerate(poses):
            joints.write(pose)
            draw_kit(models, kit, sentry=i != 0)
        # Draw the timber last. A post hidden by a wall or actor cannot change its pixel.
        before = np.frombuffer(target.read(components=3, alignment=1), np.uint8)
        fence.render()
        pixels = target.read(components=3, alignment=1)
        changed = (before != np.frombuffer(pixels, np.uint8)).reshape(HEIGHT, WIDTH, 3)
        if n == 180:
            if changed.any():
                raise ValueError("Gate showed through the stone end during the turn")
        else:
            inspect(n, matrix, np.any(changed, axis=2)[::-1])
        if n in (1, 180, FRAMES):
            inspect_stone(n, matrix, np.frombuffer(pixels, np.uint8).reshape(HEIGHT, WIDTH, 3)[::-1])
        Image.frombytes("RGB", (WIDTH, HEIGHT), pixels, "raw", "RGB", 0, -1).save(output / f"{n}.png")
    ctx.release()


def verify(movie, output):
    head = subprocess.check_output(["ffprobe", "-v", "error", "-select_streams", "v:0", "-show_entries",
                                    "stream=width,height,avg_frame_rate,duration", "-of", "json", str(movie)])
    stream, = json.loads(head)["streams"]
    if (stream["width"], stream["height"], stream["avg_frame_rate"]) != (WIDTH, HEIGHT, "30/1") or \
            abs(float(stream["duration"]) - FRAMES / 30.) > .001:
        raise ValueError("Expected twelve seconds at 960×540, 30 fps")
    # Decode every frame. Compare five reduced frames to fresh renders to
    # catch an unrelated movie with the correct duration and dimensions.
    raw = subprocess.check_output(["ffmpeg", "-v", "error", "-xerror", "-nostdin", "-threads", "1", "-i",
                                   str(movie), "-vf", "scale=96:54:flags=area", "-vsync", "0",
                                   "-pix_fmt", "rgb24", "-f", "rawvideo", "-"])
    frames = np.frombuffer(raw, np.uint8).reshape(FRAMES, 54, 96, 3)
    errors = []
    patches = []
    for n in (1, 25, 180, 335, FRAMES):
        with Image.open(output / f"{n}.png") as image:
            reference = np.asarray(image).reshape(54, 10, 96, 10, 3).mean(axis=(1, 3))
        delta = np.abs(reference - frames[n - 1])
        errors.append(delta.mean())
        # The exposed end covers too little of the screen to reject an older
        # walk by frame mean alone. Compare 60 px square regions as well.
        patches.append(delta.reshape(9, 6, 16, 6, 3).mean(axis=(1, 3, 4)).max())
    print(f"Decoded {len(frames)} frames, largest mean sample difference {max(errors):.2f}/255, "
          f"largest local difference {max(patches):.2f}/255")
    if max(errors) > 5 or max(patches) > 12:
        raise ValueError("Movie does not match the recorded fence walk")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("trace", type=Path, help="build/reports/fence.bin from WesternFenceTest")
    parser.add_argument("output", type=Path, help="Directory for sampled stills")
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--render", type=Path, help="Render and verify a new MP4")
    mode.add_argument("--verify", type=Path, help="Verify an existing MP4")
    args = parser.parse_args()
    views(args.apk, args.trace, args.output)
    if args.render:
        # The ordinary NightRouteRecorder layout includes the live cutaways.
        replay(args.apk, args.trace, args.render, FRAMES, bunker=True)
    if args.render or args.verify:
        verify(args.render or args.verify, args.output)
