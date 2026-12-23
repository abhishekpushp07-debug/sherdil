"""Recover the noise cue radius from visible depth rather than its input uniform."""
from argparse import ArgumentParser
from pathlib import Path

import numpy as np
from PIL import Image

from chowki_orbit import camera, landscape


def check(apk, output):
    width, height = 800, 600
    ctx, target, program, maps, _, batches = landscape(apk, width, height, mission=True)
    if "soundRing" not in program:
        raise ValueError("Player sounds have no visible world radius")
    output.mkdir(parents=True, exist_ok=True)
    program["evening"].value = 1.
    program["boots"].value = program["deckBoots"].value = (-500., -500.)
    row, col = np.indices((height, width))
    for name, x, z, radius, eye, yaw, pitch in (
            ("yard", 94., 112., 6., (94., 18., 114.), 0., -82.),
            ("snow", 63., 122., 7.2, (63., 20., 124.), 0., -83.),
            ("roof", 84., 96., 1., (84., 13., 97.), 0., -80.),
            ("wood", 87.6, 98.05, 9., (90.5, 8., 99.), -103., -18.)):
        matrix = camera(eye, yaw, pitch, width / height)
        program["eye"].value = eye
        program["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())

        def render(strength):
            program["soundRing"].value = (x, z, radius, strength)
            target.clear(1, 0, 1, 1, depth=1)
            for _, mesh, _, _, _ in batches:
                mesh.render()
            raw = target.read(components=3, alignment=1)
            depth = target.read(attachment=-1, components=1, dtype="f4")
            return (np.frombuffer(raw, np.uint8).reshape(height, width, 3)[::-1],
                    np.frombuffer(depth, np.float32).reshape(height, width)[::-1])

        bare, depth = render(0.)
        active, current = render(1.)
        faded, _ = render(.5)
        off, _ = render(0.)
        if not np.array_equal(depth, current) or not np.array_equal(off, bare):
            raise ValueError("Depth changed or the circle survived the sound")
        delta = np.max(np.abs(active.astype(float) - bare), axis=2)
        clip = np.stack((2 * (col + .5) / width - 1, 1 - 2 * (row + .5) / height,
                         2 * depth - 1, np.ones_like(depth)), axis=2)
        world = clip @ np.linalg.inv(matrix).T
        xx, yy, zz = np.moveaxis(world[:, :, :3] / world[:, :, 3:], -1, 0)
        dist = np.hypot(xx - x, zz - z)
        mask = delta > 8
        samples = dist[mask]
        if len(samples) < 100:
            raise ValueError(f"Missing {name} pulse, only {len(samples)} pixels")
        error = np.abs(samples - radius)
        print(f"{name} {len(samples)} pixels, median {np.median(samples):.3f} m, worst {error.max():.3f} m")
        if abs(np.median(samples) - radius) > .038 or error.max() > .20:
            raise ValueError(f"Changed audible radius at {name}")
        if name == "roof" and np.abs(yy[mask] - 7.009).max() > .014:
            raise ValueError("Ring appeared on a roof fitting")
        # Pehli Raat follows the unquantized slope of NightLandscape.nightLevel.
        surface = np.clip((142.5 - zz[mask]) / 6., 0., 4.)
        if name in ("snow", "yard") and np.any(np.abs(yy[mask] - surface) > .04):
            raise ValueError(f"Ring left the terrain by {np.max(np.abs(yy[mask] - surface)):.3f} m")
        if name == "wood" and np.any((np.abs(yy[mask] - 4.) > .12) & (np.abs(yy[mask] - 7.009) > .014)):
            raise ValueError("Ring leaked onto a wall")
        falloff = np.abs(faded.astype(float) - (active.astype(float) + bare) / 2.)
        if falloff.max() > 1.01:
            raise ValueError("The sound did not fade linearly")
        Image.fromarray(active).save(output / f"{name}.png")
    ctx.release()


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    check(args.apk, args.output)
