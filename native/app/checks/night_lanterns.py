"""Inspect Pehli Raat buildings on desktop EGL. Static detail views, not Android captures."""
import argparse
import math
from pathlib import Path

import numpy as np
from PIL import Image

from chowki_orbit import camera, landscape


def inspect(apk, directory):
    width, height = 800, 500
    directory.mkdir(parents=True, exist_ok=True)
    context, target, program, textures, heights, batches = landscape(apk, width, height, mission=True)
    if not {-1, -2, -3, 232, 237, 240}.issubset({key for *_, key in batches}):
        raise ValueError("Missing floors, roofs, window walls or door")
    program["boots"].value = (80., 138.)

    def capture(eye, focus, name, night=True):
        dx, dy, dz = np.subtract(focus, eye)
        yaw = math.degrees(math.atan2(dx, -dz))
        tilt = math.degrees(math.atan2(dy, math.hypot(dx, dz)))
        view = camera(np.array(eye), yaw, tilt, width / height)
        program["eye"].value = eye
        program["m"].write(np.ascontiguousarray(view.T, dtype="f4").tobytes())
        program["evening"].value = float(night)
        target.clear(1, 0, 1, 1, depth=1)
        for _, vao, *_ in batches:
            vao.render()
        frame = Image.frombytes("RGB", (width, height), target.read(components=3, alignment=1),
                                "raw", "RGB", 0, -1)
        frame.save(directory / (name + ".png"))
        pixels = np.asarray(frame)
        if np.any(np.all(pixels == [255, 0, 255], axis=2)):
            raise ValueError(f"Missing geometry in {name}")

        def patch(x, y, z, radius=2):
            px, py, _, w = view @ (x, y, z, 1.)
            i, j = int(width * (.5 + .5 * px / w)), int(height * (.5 - .5 * py / w))
            if w <= 0 or not (radius <= i < width-radius and radius <= j < height-radius):
                raise ValueError(f"Probe outside {name}")
            return np.median(pixels[j-radius:j+radius+1, i-radius:i+radius+1], axis=(0, 1))

        return patch

    failures = []
    for name, x, z, wx, wz in (("armoury", 54.3, 92., 51.75, 100.), ("signal", 81.95, 93., 82.5, 99.)):
        # The same camera and assets in both passes. Day removes the lights while retaining
        # the baked colours. Face southeast to keep the western sunset out of the probes.
        entrance = ((x-.95, 5.6, z-4.65), (x, 5.35, z))
        night = capture(*entrance, name + "-entry")
        day = capture(*entrance, name + "-control", night=False)
        sill = capture((x-.64, 4.97, z-1.34), (x, 4.18, z), name + "-sill")
        window = capture((wx-1.18, 5.52, wz+2.27), (wx, 5.69, wz), name + "-window")

        bulb = night(x, 6.55, z-.29)
        hood = night(x, 6.753, z-.33)
        glass = window(wx+.11, 5.61, wz+.058)
        crossbar = window(wx+.11, 5.70, wz+.054)
        rebate = window(wx-.31, 5.47, wz+.054)
        centre = sill(x, 4.036, z-.125)
        edges = [sill(x+dx, 4.036, z-.125)[0] for dx in (-.57, .57)]
        # Sample the snow just beyond the worn timber. Subtract the base blue-hour red
        # response and compare the same surface outside the pool, away from the pole lamp.
        def lift(offset):
            point = (x + offset, 4., z-.43)
            return night(*point)[0] - .61 * day(*point)[0]
        pool = lift(0.) - lift(-1.95)
        print(f"{name} median RGB: lamp {bulb}, hood {hood}, pane {glass}, sash {crossbar}, "
              f"rebate {rebate}, tread {centre}, edge reds {edges[0]:.0f}/{edges[1]:.0f}, "
              f"local red lift {pool:.1f}/255")
        if bulb[0] - bulb[2] < 70 or bulb[0] - hood[0] < 90:
            failures.append(name + " shielded lamp")
        if glass[0] - glass[2] < 75 or glass[0] - max(crossbar[0], rebate[0]) < 95:
            failures.append(name + " window spill or dark interruptions")
        if centre[0] - centre[2] < 85 or centre[0] - max(edges) < 16:
            failures.append(name + " warm tread falloff")
        if pool < 45:
            failures.append(name + " entrance light pool")
    if failures:
        raise RuntimeError("Check " + ", ".join(failures))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    inspect(args.apk, args.output)
