"""Render camera moves past three packaged Pehli Raat structures on desktop EGL."""
import argparse
import math
from pathlib import Path
import subprocess

import numpy as np
from PIL import Image

from chowki_orbit import camera, landscape
from night_post import VIEWS


# Travel in map metres along the photographed face, keeping the same focus point.
SHOTS = (("sandbags", (.92, .40, -.43)), ("signal", (-1.66, .32, 1.44)),
         ("armoury", (2.48, .71, 1.42)))


def tour(apk, movie):
    width, height, frames = 960, 540, 81
    context, target, program, textures, _, batches = landscape(apk, width, height, mission=True)
    program["evening"].value = 1.
    program["boots"].value = (-500., -500.)
    with subprocess.Popen([
        "ffmpeg", "-v", "error", "-nostdin", "-f", "rawvideo", "-pix_fmt", "rgb24",
        "-s", f"{width}x{height}", "-r", "30", "-i", "-", "-vf", "vflip", "-c:v", "libx264",
        "-threads", "2", "-crf", "16", "-preset", "fast", "-pix_fmt", "yuv420p", "-movflags",
        "+faststart", "-n", str(movie)
    ], stdin=subprocess.PIPE) as encoder:
        for name, travel in SHOTS:
            middle, focus, _, _ = VIEWS[name]
            for i in range(frames):
                t = i / (frames - 1)
                slide = 1.4*t + .6*t*t*(3-2*t) - 1
                eye = np.add(middle, np.multiply(travel, slide))
                x, y, z = focus - eye
                view = camera(eye, math.degrees(math.atan2(x, -z)),
                              math.degrees(math.atan2(y, math.hypot(x, z))), width / height)
                program["m"].write(np.ascontiguousarray(view.T, dtype="f4").tobytes())
                program["eye"].value = tuple(eye)
                planes = np.concatenate([view[3] + view[:3], view[3] - view[:3]])
                target.clear(1, 0, 1, 1, depth=1)
                for box, vao, *_ in batches:
                    if not np.any(planes[:, :3] @ box[:3] + planes[:, 3] + np.abs(planes[:, :3]) @ box[3:] < 0):
                        vao.render()
                frame = target.read(components=3, alignment=1)
                pixels = np.frombuffer(frame, np.uint8).reshape(height, width, 3)
                if np.any(np.all(pixels == (255, 0, 255), axis=2)):
                    raise RuntimeError(f"Uncovered background in {name} at frame {i}")
                if i in {0, frames // 2, frames - 1}:
                    Image.fromarray(pixels[::-1]).save(movie.with_name(f"{movie.stem}-{name}-{i}.png"))
                encoder.stdin.write(frame)
            print(name, frames, flush=True)
        encoder.stdin.close()
        if encoder.wait():
            raise RuntimeError("Outpost film encoding failed")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    tour(args.apk, args.output)
