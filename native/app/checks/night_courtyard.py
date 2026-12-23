"""N040.24. Compare the walked turn at the stair and protect the entry approach."""
from argparse import ArgumentParser
from pathlib import Path

import numpy as np
from PIL import Image

from chowki_orbit import camera, landscape


# NightVistaTest spawn, southern BunkerEntryTest sight, then TankReturnTest 150, 210 and 240.
# Keep patrol, moving shadows, and overlay out of this static ground comparison.
VIEWS = {
    "entry": ((82.82634, 2.05595, 144.06111), 335., 6.52632),
    "trench": ((81.12682, 4.95723, 134.17502), 359., -1.35853),
    "court": ((105.09523, 8.65, 113.66296), 302.10205, -9.47368),
    "turn": ((97.98016, 7.95441, 105.94510), 291., -9.47368),
    "stair": ((94.35596, 6.66740, 101.00568), 291., -9.47368),
}
WIDTH, HEIGHT = 960, 540


def capture(apk, destination):
    ctx, target, shader, maps, _, batches = landscape(apk, WIDTH, HEIGHT, mission=True)
    shader["evening"].value = 1.
    shader["boots"].value = shader["deckBoots"].value = (-500., -500.)
    destination.mkdir(exist_ok=True, parents=True)
    for name, (eye, yaw, pitch) in VIEWS.items():
        matrix = camera(np.array(eye), yaw, pitch, WIDTH / HEIGHT)
        shader["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())
        shader["eye"].value = eye
        target.clear(1, 0, 1, 1, depth=1)
        for _, vao, _, _, _ in batches:
            vao.render()
        raw = target.read(components=3, alignment=1)
        Image.frombytes("RGB", (WIDTH, HEIGHT), raw, "raw", "RGB", 0, -1).save(destination / f"{name}.png")
        depth = target.read(attachment=-1, components=1, dtype="f4")
        np.save(destination / f"{name}.npy", np.frombuffer(depth, np.float32).reshape(HEIGHT, WIDTH)[::-1])
    ctx.release()


def compare(reference, candidate):
    row, col = np.indices((HEIGHT, WIDTH))
    for name, (eye, yaw, pitch) in VIEWS.items():
        def load(folder):
            with Image.open(folder / f"{name}.png") as image:
                return np.asarray(image, np.int16), np.load(folder / f"{name}.npy")
        before, depth = load(reference)
        after, current = load(candidate)
        if not np.array_equal(depth, current):
            raise ValueError(f"Scene depth changed at {name}")
        diff = after - before
        changed = np.max(np.abs(diff), axis=2) > 1
        print(f"{name} changed {changed.sum()} pixels")
        if name == "entry":
            if changed.any():
                raise ValueError("Changed the opening view")
            continue

        # Test the frontmost world samples, including shadows at the stair toe.
        inv = np.linalg.inv(camera(np.array(eye), yaw, pitch, WIDTH / HEIGHT))
        clip = np.stack([2 * (col + .5) / WIDTH - 1, 1 - 2 * (row + .5) / HEIGHT,
                         2 * depth - 1, np.ones_like(depth)], axis=2)
        points = clip @ inv.T
        x, y, z = np.moveaxis(points[:, :, :3] / points[:, :, 3:], -1, 0)
        ground = abs(y - 4.) < .01
        if np.any(changed & ~(ground & (x > 87.5) & (x < 95.6) & (z > 97.) & (z < 114.9))):
            raise ValueError(f"Unrelated geometry or terrain changed in {name}")

        if name == "trench":
            # Only the patch beyond the gap between the two eastern walls is
            # visible. Keep the trench itself and the entire foreground intact.
            if changed.sum() > 400 or np.any(changed & ((col < 700) | (col > 835) | (row < 266) | (row > 288))):
                raise ValueError("Changed the southern approach outside the eastern gap")
            continue

        # Survey stations measured from the first tread to the eastern trench.
        # Compare the same ground before and after. The shoulders must stay intact.
        delta = diff @ [.21, .72, .07]
        stations = {"court": [(91.82, 109.1), (90.35, 105.2), (89.7, 102.5)],
                    "turn": [(89.7, 102.5), (89.32, 100.2), (88.58, 98.05)],
                    "stair": [(89.32, 100.2), (88.58, 98.05)]}
        for east, south in stations[name]:
            strip = ground & (abs(z - south) < .28)
            centre = strip & (abs(x - east) < .20)
            shoulders = strip & (abs(x - east) > 1.4) & (abs(x - east) < 2.0)
            if min(centre.sum(), shoulders.sum()) < 30:
                raise ValueError(f"Missing visible samples at {east}, {south}")
            gain = np.mean(delta[centre])
            spread = np.mean(np.abs(delta[shoulders]))
            print(f"  ({east}, {south}) centre {gain:+.1f}, shoulder {spread:.2f}")
            if not 5 < gain < 32 or spread > .5:
                raise ValueError(f"Lost or over-wide wear at {east}, {south}")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--record", type=Path, help="Create a reference before changing the material")
    mode.add_argument("--against", type=Path, help="Compare this material to a reference directory")
    parser.add_argument("--output", type=Path, help="Directory for candidate images and depth")
    args = parser.parse_args()
    if args.record:
        if args.output or args.record.exists():
            parser.error("Choose a new --record directory and omit --output")
        capture(args.apk, args.record)
    else:
        if not args.output or args.output.resolve() == args.against.resolve():
            parser.error("Choose a separate --output directory")
        capture(args.apk, args.output)
        compare(args.against, args.output)
