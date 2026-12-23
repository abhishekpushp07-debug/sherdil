"""Measure the cache hint from a standing approach up the southern slope, without HUD."""
import argparse
import math
from pathlib import Path

import numpy as np
from PIL import Image

from chowki_orbit import camera, landscape


def inspect(apk):
    width, height = 1280, 720
    ctx, target, program, maps, _, batches = landscape(apk, width, height, mission=True)
    # A 1.64 m eye above the sloping approach, four metres from the broken rail.
    eye = (111.15, 4.96, 122.6)
    dx, dy, dz = np.subtract((110.86, 5.21, 117.6), eye)
    yaw = math.degrees(math.atan2(dx, -dz))
    pitch = math.degrees(math.atan2(dy, math.hypot(dx, dz)))
    view = camera(np.array(eye), yaw, pitch, width / height)
    program["m"].write(np.ascontiguousarray(view.T, dtype="f4").tobytes())
    program["eye"].value = eye
    program["evening"].value = 1.
    program["boots"].value = program["deckBoots"].value = (-500., -500.)

    def depth():
        return np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)

    target.clear(1, 0, 1, 1, depth=1)
    pieces = {}
    for _, vao, triangles, _, key in batches:
        if key == 10310:
            raise ValueError("Undiscovered suppressor is already visible")
        if key in (208, 209):
            pieces[key] = vao, triangles
        else:
            vao.render()
    tank, _ = pieces[208]
    crate, count = pieces[209]
    if count <= 12:
        raise ValueError("Missing crate or displaced board")
    terrain = depth()
    tank.render()
    vessel = depth()
    # The last prism of 209 is the loose rail. Keep all other geometry in
    # the depth buffer, including the rest of the crate, for the final draw.
    crate.render(vertices=(count - 12) * 3)
    closed = depth()
    crate.render(first=(count - 12) * 3, vertices=36)
    full = depth()
    rgb = target.read(components=3, alignment=1)
    image = Image.frombytes("RGB", (width, height), rgb, "raw", "RGB", 0, -1)
    tank_pixels = ((vessel < terrain) & (full == vessel)).sum()
    crate_pixels = (full < vessel).sum()
    samples, = np.where(full < closed)
    print(f"Visible pixels | tank {tank_pixels} | crate {crate_pixels} | last prism {len(samples)}")
    if tank_pixels < 40_000 or crate_pixels < 10_000 or len(samples) < 1_000:
        raise ValueError("Insufficient visible tank, crate or timber")

    # Distinguish a lifted plank from a flush diagonal brace. Unproject
    # frontmost samples only and subtract the grade before measuring tilt.
    clip = np.stack([2 * (samples % width + .5) / width - 1,
                     2 * (samples // width + .5) / height - 1,
                     2 * full[samples] - 1, np.ones(len(samples))])
    world = np.linalg.inv(view) @ clip
    x, y, z = world[:3] / world[3]
    y -= np.clip((142.5 - z) / 6, 0., 4.)
    lifted = z > 118.81
    west = lifted & (x < 112.25)
    east = lifted & (x > 112.70)
    if min(west.sum(), east.sum()) < 100:
        raise ValueError("Both ends must stand proud of the south face")
    rise = np.median(y[east]) - np.median(y[west])
    print(f"Beyond south face {lifted.sum()}px | west to east rise {rise:.3f} m")
    if not .15 < rise < .42:
        raise ValueError("Rail no longer hangs down at its western end")
    return image


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("output", type=Path, help="output PNG path")
    args = parser.parse_args()
    image = inspect(args.apk)
    args.output.parent.mkdir(exist_ok=True, parents=True)
    image.save(args.output, format="PNG")
