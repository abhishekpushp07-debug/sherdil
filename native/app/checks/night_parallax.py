"""Measure movement of the actual first rock, ridge skyline and sky during a 5 m sidestep."""
from argparse import ArgumentParser
from pathlib import Path

import numpy as np
from PIL import Image

from chowki_orbit import camera, landscape


def sweep(apk, output):
    w, h = 640, 360
    context, target, program, textures, _, batches = landscape(apk, w, h, True)
    output.mkdir(exist_ok=True, parents=True)
    program["evening"].value = 1.0
    program["boots"].value = (-500., -500.)
    sky = crest = stone = None
    shifts = []

    def capture():
        return np.frombuffer(target.read(components=3, alignment=1), dtype=np.uint8).reshape(h, w, 3)[::-1]

    for metre in range(6):
        eye = (75.5 + metre, 2.9, 143.)
        program["eye"].value = eye
        matrix = camera(eye, 0., 6., w/h)
        program["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())
        target.clear(1, 0, 1, 1, depth=1)
        # Read each stage of the same depth buffer, so only visible fragments count.
        for _, vao, _, layer, _ in batches:
            if layer == 0:
                vao.render()
        air = capture().astype(np.int16)
        if np.any(np.all(air == (255, 0, 255), axis=2)) or np.ptp(air) < 40:
            raise RuntimeError("Missing sky")
        for _, vao, _, layer, _ in batches:
            if layer == 85:
                vao.render()
        ridge = np.any(capture() != air, axis=2)
        if not np.all(ridge.any(axis=0)):
            raise RuntimeError("An open edge in the mountain ring")
        horizon = np.argmax(ridge, axis=0)
        if np.ptp(horizon) < 25:
            raise RuntimeError("No measurable peak")
        for _, vao, _, layer, key in batches:
            if layer not in (0, 85) and key != 215:
                vao.render()
        ground = capture()
        for _, vao, _, _, key in batches:
            if key == 215:
                vao.render()
        frame = capture()
        cols = np.nonzero(np.any(ground != frame, axis=2))[1]
        if len(cols) < 180 or min(cols) == 0 or max(cols) == w - 1:
            raise RuntimeError("Approach boulder missing or cropped")
        x = float(cols.mean())
        if metre == 0:
            sky, crest, stone = air, horizon, x
        drift = float(np.abs(air - sky).mean())
        # Compare the same fixed-width portion of skyline at each possible offset.
        errors = [np.abs(crest[delta:delta+w-48] - horizon[:w-48]).mean() for delta in range(49)]
        shift = int(np.argmin(errors))
        # Rock 215 is centred at z=131 m. Its projected speed follows the focal length.
        pixels_per_metre = matrix[0, 0] * w * .5 / (eye[2] - 131.)
        if drift > .12 or abs(stone - x - metre * pixels_per_metre) > 8.0:
            raise RuntimeError(f"Check sky or foreground movement at {metre} metres")
        if metre and not (0 < shift < stone - x and errors[shift] < errors[0]):
            raise RuntimeError(f"Check the ridge motion at {metre} metres")
        shifts.append((metre, stone - x, shift, drift))
        Image.fromarray(frame).save(output / f"step-{metre}.png")
    print("metres,rock_px,ridge_px,sky_mean_channel_change")
    for row in shifts:
        print("%d,%.2f,%d,%.4f" % row)


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    sweep(args.apk, args.output)
