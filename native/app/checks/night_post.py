"""Inspect visible outpost architecture in a static Pehli Raat scene on desktop EGL."""
import argparse
import math
from pathlib import Path

import numpy as np
from PIL import Image

from chowki_orbit import camera, landscape


# Eye, look-at point, the selected roof and walls, and minimum visible footprint in pixels.
VIEWS = {
    "ridge-defence": ((78.1, 5.83, 124.9), (83.0, 7.2, 104.0), {201}, 30_000),
    "sandbags": ((78.2, 5.15, 119.8), (74.55, 5.25, 115.0), {200}, 80_000),
    "signal": ((74.8, 5.6, 85.0), (84.0, 7.34, 96.0), {-2, 230, 231, 232, 233}, 60_000),
    "armoury": ((64.0, 5.6, 84.25), (54.0, 6.26, 96.0), {-3, 234, 235, 236, 237, 238, 240}, 120_000),
}


def inspect(apk, output):
    width, height = 1280, 720
    output.mkdir(parents=True, exist_ok=True)
    context, target, program, textures, _, batches = landscape(apk, width, height, mission=True)
    program["evening"].value = 1.
    program["boots"].value = (-500., -500.)
    present = {key for *_, key in batches}

    def capture():
        return np.frombuffer(target.read(components=3, alignment=1), np.uint8).reshape(height, width, 3)[::-1]

    failures = []
    for name, (eye, focus, pieces, minimum) in VIEWS.items():
        if missing := pieces - present:
            raise ValueError(f"{name} missing scene batches {sorted(missing)}")
        dx, dy, dz = np.subtract(focus, eye)
        yaw = math.degrees(math.atan2(dx, -dz))
        tilt = math.degrees(math.atan2(dy, math.hypot(dx, dz)))
        view = camera(np.array(eye), yaw, tilt, width / height)
        program["m"].write(np.ascontiguousarray(view.T, dtype="f4").tobytes())
        program["eye"].value = eye
        target.clear(1, 0, 1, 1, depth=1)
        # Start with the buildings or wall absent. Complete the same depth buffer so
        # the visible footprint excludes the mountain, crossing props and occluded faces.
        for _, vao, _, _, key in batches:
            if key not in pieces:
                vao.render()
        background = capture()
        for _, vao, _, _, key in batches:
            if key in pieces:
                vao.render()
        frame = capture()
        Image.fromarray(frame).save(output / f"{name}.png")
        if np.any(np.all(frame == (255, 0, 255), axis=2)):
            failures.append(name + " uncovered background")
        rows, cols = np.nonzero(np.any(frame != background, axis=2))
        if len(rows) < minimum:
            failures.append(f"{name} visible pixels {len(rows)} below {minimum}")
            continue
        margin = min(cols.min(), rows.min(), width - 1 - cols.max(), height - 1 - rows.max())
        # Compute tonal range on the subject alone. A bright sky cannot make flat walls pass.
        grey = frame[rows, cols] @ np.array([.2126, .7152, .0722])
        dark, light = np.percentile(grey, [10, 90])
        print(f"{name} visible={len(rows)}px margin={margin}px luma10-90={dark:.1f}..{light:.1f}")
        if margin < 24 or light - dark < 23:
            failures.append(name + " cropped or low contrast")
    if failures:
        raise RuntimeError(", ".join(failures))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    inspect(args.apk, args.output)
