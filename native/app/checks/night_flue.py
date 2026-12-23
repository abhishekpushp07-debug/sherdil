"""Probe the corrugated roof below the armoury flue during the actual approach."""
from argparse import ArgumentParser
from pathlib import Path

import numpy as np

from chowki_orbit import camera, landscape
from night_clearance import snapshots
from night_deck import positions


def check(apk, tape):
    ctx, target, ground, maps, _, batches = landscape(apk, 960, 540, mission=True)
    ground["evening"].value = 1.
    roof, = [vao for _, vao, _, _, key in batches if key == -3]
    contrasts = []
    for frame, eye, yaw, pitch, _, _, shown, _ in snapshots(tape, True):
        if frame not in (30, 45, 60, 75):
            continue
        if -3 not in shown:
            raise ValueError("Roof absent on approach")
        view = camera(eye, yaw, pitch, 960 / 540)
        ground["eye"].value = eye
        ground["m"].write(np.ascontiguousarray(view.T, dtype="f4").tobytes())
        target.clear(depth=1)
        roof.render()
        ids, (x, y, z) = positions(target, view)
        rgb = np.frombuffer(target.read(components=3, alignment=1), np.uint8).reshape(-1, 3)
        luma = rgb[ids] @ np.array([.2126, .7152, .0722])
        # Far enough east to clear the rain cap, short of the lower drift.
        # Use the same run of folds for the sunny and sheltered strips.
        metal = (x > 57.73) & (x < 58.88) & (abs(y - 10. + .68*(z - 96.)) < .09)
        off = z - 97.55 - (x - 57.15)*(.20/.88)
        dark = luma[metal & (abs(off) < .14)]
        bright = luma[metal & (abs(off + .57) < .14)]
        if min(len(dark), len(bright)) < 20:
            raise ValueError(f"Flue probe hidden at {frame}")
        print(frame, "sun and shade", round(bright.mean(), 1), round(dark.mean(), 1))
        contrasts.append(bright.mean() - dark.mean())
    if len(contrasts) != 4 or min(contrasts) < 15:
        raise ValueError("No clear chimney shadow along the solar bearing")


if __name__ == "__main__":
    cli = ArgumentParser(description=__doc__)
    cli.add_argument("apk", type=Path)
    cli.add_argument("tape", type=Path)
    args = cli.parse_args()
    check(args.apk, args.tape)
