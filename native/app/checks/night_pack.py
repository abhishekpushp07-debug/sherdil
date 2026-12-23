"""Compare four loadouts in one unchanged rear inspection view of the recorded soldier."""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZipFile

import moderngl as gl
import numpy as np
from PIL import Image, ImageDraw, ImageFont

from night_rail_contact import joints, route
from night_replay import camera, cloth, draw_kit, rig_mesh


def inspect(apk, trace, output):
    ctx = gl.create_standalone_context(backend="egl")
    width, height = 384, 492
    target = ctx.simple_framebuffer((width * 2, height * 2))
    target.use()
    ctx.enable(gl.DEPTH_TEST)
    shader = cloth(ctx)
    with ZipFile(apk) as package:
        path = "assets/materials/patrol.filamat"
        if package.read(path) != (Path(__file__).resolve().parents[1] / "src/main" / path).read_bytes():
            raise ValueError("Mismatched soldier material")
        models = {key: rig_mesh(ctx, shader, package.read(f"assets/patrol/{key}.bin"))
                  for key in ("soldier", "insas", "ruck1", "ruck2", "ruck3")}

    # The same measured pose, lighting and camera for each frame. Change only the load.
    _, _, pose = list(route(trace))[314]
    bones = ctx.texture((4, 69), 4, np.frombuffer(pose, ">f4").astype("f4").tobytes(), dtype="f4")
    bones.filter = (gl.NEAREST, gl.NEAREST)
    bones.use(0)
    shader["materialParams_joints"].value = 0
    chest = joints(pose)[3]
    aim = (chest @ [0., 1.23, .07, 1.])[:3]
    yaw = np.arctan2(-chest[0, 2], chest[2, 2]) + np.radians(14)
    eye = aim + [-2.6 * np.sin(yaw), .18, 2.6 * np.cos(yaw)]
    matrix = camera(eye, np.degrees(yaw), -3.96, width / height)
    matrix[:2] *= 2.2
    shader["eye"].value = tuple(eye)
    shader["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())

    board = Image.new("RGB", (4 * width, height + 60), "#182321")
    labels = ImageDraw.Draw(board)
    font = ImageFont.truetype("DejaVuSans.ttf", 20)
    area = 0
    for level, caption in enumerate(("No pack", "Daypack", "Side pouches", "Bedroll")):
        target.clear(.73, .76, .76, 1, depth=1)
        draw_kit(models, "insas" + (f"+{level}" if level else ""))
        depth = np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)
        picture = Image.frombytes("RGB", target.size, target.read(components=3), "raw", "RGB", 0, -1)
        # OpenGL depth starts at the bottom row, PIL images start at the top.
        pixels = np.asarray(picture, dtype=np.int16)[::-1].reshape(-1, 3)
        if level == 0:
            bare = depth
        else:
            closer = depth < bare
            total = int(closer.sum())
            distinct = np.max(np.abs(pixels - previous), axis=1) > 10
            changed = int((distinct & (depth < last)).sum())
            print(f"L{level} visible pack area {total / 4:.0f} px, newly distinct {changed / 4:.0f} px")
            if total < max(25000, area * 1.1) or changed < 4000:
                raise ValueError(f"Indistinct pack at level {level}")
            area = total
        last, previous = depth, pixels
        board.paste(picture.resize((width, height), Image.Resampling.LANCZOS), (width * level, 0))
        labels.text((width * (level + .5), height + 30), f"{level}   /   {caption}",
                    fill="#e8ede8", anchor="mm", font=font)
    board.save(output)


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("trace", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    inspect(args.apk, args.trace, args.output)
