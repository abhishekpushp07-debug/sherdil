"""N040.25. Compare the same world samples before, during and after the mission flare."""
from argparse import ArgumentParser
from io import BytesIO
from pathlib import Path

import numpy as np
from PIL import Image

from chowki_orbit import camera, landscape

WIDTH, HEIGHT = 960, 540
# WesternSaddleTest 1/2, ArmouryPassageTest 191/255/345 and BunkerEntryTest 336.
# Freeze these lenses and omit the moving soldier, shadow and HUD to compare the
# gate, brass and shelter. FlarePoolTest checks the actual timing separately.
VIEWS = {
    # Look back from behind the two stone walls at the notch in the ridge.
    "lee": ((-2., 8., 115.5), 90., -30.),
    "west": ((83.580605, 8.193075, 114.648514), 259., -7.924461),
    "east": ((104.580635, 8.193104, 114.648354), 259., -7.924560),
    "door": ((53.147812, 6.221587, 86.697327), 172.182617, -9.473684),
    "inside": ((53.873989, 6.105194, 92.686798), 174., -9.473684),
    "gable": ((57.597179, 6.105194, 94.344467), 234., -9.473684),
    "signal": ((82.692993, 6.105194, 91.546158), 146.897507, -9.473684),
}


def inspect(name, matrix, depth, dusk, burn):
    row, col = np.indices((HEIGHT, WIDTH))
    clip = np.stack((2 * (col + .5) / WIDTH - 1, 1 - 2 * (row + .5) / HEIGHT,
                     2 * depth - 1, np.ones_like(depth)), axis=2)
    world = clip @ np.linalg.inv(matrix).T
    x, y, z = np.moveaxis(world[:, :, :3] / world[:, :, 3:], -1, 0)
    changed = np.any(burn != dusk, axis=2)
    radius2 = (x - 35.) ** 2 + (z - 108.) ** 2
    if np.any(changed & ((radius2 > 55.2 ** 2) | (y > 18.))):
        raise ValueError(f"Flare leaked past the footprint or onto the range at {name}")
    if name in ("inside", "gable"):
        if changed.any():
            raise ValueError(f"Flare lit {changed.sum()} sheltered pixels at {name}")
        print(f"{name} ceiling, walls and floor unchanged")
        return
    before, after = (image @ [.2126, .7152, .0722] for image in (dusk, burn))
    delta = after - before
    if name == "lee":
        # Cast from the west lip to the 4 m shelf. At the saddle the same
        # elevation has an open path to the overhead light above the fence.
        floor = (x > 2.8) & (x < 4.5) & (abs(y - 4.) < .012)
        shade = floor & (abs(z - 113.) < 1.)
        gap = floor & (abs(z - 118.4) < .65)
        leak = changed[shade].sum()
        print(f"Behind stone {leak}/{shade.sum()} changed, saddle +{delta[gap].mean():.1f}")
        if min(shade.sum(), gap.sum()) < 400 or leak or delta[gap].mean() < 12:
            raise ValueError("Flare bleeding through stone or missing the saddle")
    elif name in ("west", "east"):
        gate = (abs(x - 5.7) < .19) & (abs(z - 118.) < 1.5) & (y > 4.02)
        centre = (radius2 < 100.) & (abs(y - 4.) < .01)
        if gate.sum() < 70 or centre.sum() < 1000:
            raise ValueError(f"Lost the gate or flare centre at {name}")
        glow = delta[gate].mean()
        peak = delta[centre].mean()
        print(f"{name} gate +{glow:.1f} centre +{peak:.1f}")
        rgb = (burn.astype(float) - dusk)[centre].mean(axis=0)
        print(f"{name} flare centre RGB lift {rgb.round(1)}")
        if not rgb[0] > rgb[1] + 8 > rgb[2] + 16:
            raise ValueError("Missing warm pool against the cold shelf")
        if not 18. < glow < peak < 50.:
            raise ValueError(f"Missing or excessive light at {name}")
    elif name == "door":
        lever = (abs(x - 53.858) < .14) & (abs(y - 5.09) < .038) & (abs(z - 92.086) < .003)
        plate = (abs(x - 53.755) < .09) & (abs(y - 5.09) < .16) & (abs(z - 92.107) < .004)
        if lever.sum() < 90 or plate.sum() < 240:
            raise ValueError("Missing lever or iron plate")
        contrasts = [np.median(image[lever]) - np.median(image[plate]) for image in (before, after)]
        print(f"Latch contrast dusk={contrasts[0]:.1f} flare={contrasts[1]:.1f}")
        if min(contrasts) < 60 or delta[lever].mean() < 16:
            raise ValueError("Unlit or indistinct brass against iron")
        # N040.11. The projecting grip ends over wood beyond the iron plate.
        # Sample the same strip of timber immediately above and below it.
        strip = (x > 53.862) & (x < 53.983)
        tip = strip & (abs(y - 5.09) < .025) & (abs(z - 92.086) < .002)
        wood = strip & (abs(y - 5.09) > .053) & (abs(y - 5.09) < .107) & (abs(z - 92.116) < .002)
        leaf = (y > 5.28) & (y < 5.935) & (z > 92.113) & (z < 92.129)
        seam = leaf & (x > 53.520) & (x < 53.532)
        board = leaf & (x > 53.56) & (x < 53.69)
        if min(tip.sum(), wood.sum(), seam.sum(), board.sum()) < 60:
            raise ValueError("Lost the projecting grip or the free edge of the closed door")
        for label, image in (("dusk", before), ("flare", after)):
            grip = np.median(image[tip]) - np.median(image[wood])
            reveal = np.median(image[board]) - np.median(image[seam])
            print(f"{label} brass over wood={grip:.1f} shaded door seam={reveal:.1f}")
            if grip < 55 or reveal < 24:
                raise ValueError(f"Indistinct brass grip or missing door seam in {label}")
    else:
        room = (abs(x - 84.) < 2.68) & (abs(z - 96.) < 2.68) & (y < 6.98)
        print(f"Signal room {room.sum()} samples")
        if room.sum() < 1000 or np.any(changed & room):
            raise ValueError("Signal shelter missing or lit")


def check_occlusion(target, ground, batches, fire, burn):
    # Reproject the same lit quads past the armoury. Include every wall,
    # disable the shoulder cutaway and compare before and after each draw.
    ground["boots"].value = ground["deckBoots"].value = (-500., -500.)
    for z in (105., 99., 96., 93., 102.):
        eye = (59.6, 5.8, z)
        yaw = np.rad2deg(np.arctan2(35. - eye[0], z - 108.))
        matrix = camera(eye, yaw, 7., WIDTH / HEIGHT)
        ground["eye"].value = eye
        ground["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())
        target.clear(1, 0, 1, 1, depth=1)
        for _, mesh, _ in batches:
            mesh.render()
        before = target.read(components=3, alignment=1)
        fire.draw(BytesIO(burn), matrix, target, 90)
        after = target.read(components=3, alignment=1)
        if z <= 99.:
            if after != before:
                raise ValueError(f"Flare visible through the armoury at {z}")
        elif fire.counts[-1] < 200:
            raise ValueError(f"Lost the unobstructed source at {z}")
        print(f"Armoury at z={z:.0f}, flare changed {fire.counts[-1]} pixels by at least 12 levels")


def check(apk, output):
    ctx, target, program, maps, _, batches = landscape(apk, WIDTH, HEIGHT, mission=True)
    if "flare" not in program:
        raise ValueError("Missing flare parameter")
    output.mkdir(exist_ok=True, parents=True)
    program["evening"].value = 1.
    program["boots"].value = program["deckBoots"].value = (-500., -500.)
    for name, (eye, yaw, pitch) in VIEWS.items():
        matrix = camera(eye, yaw, pitch, WIDTH / HEIGHT)
        program["eye"].value = eye
        program["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())

        def render(level):
            program["flare"].value = (35., 108., 1 / 55, level)
            target.clear(1, 0, 1, 1, depth=1)
            for _, mesh, _, _, _ in batches:
                mesh.render()
            raw = target.read(components=3, alignment=1)
            depth = target.read(attachment=-1, components=1, dtype="f4")
            return (np.frombuffer(raw, np.uint8).reshape(HEIGHT, WIDTH, 3)[::-1],
                    np.frombuffer(depth, np.float32).reshape(HEIGHT, WIDTH)[::-1])

        dusk, depth = render(0.)
        burn, current = render(1.)
        if not np.array_equal(depth, current):
            raise ValueError(f"Changed geometry at {name}")
        for condition, image in (("dusk", dusk), ("flare", burn)):
            Image.fromarray(image).save(output / f"{name}-{condition}.png")
        inspect(name, matrix, depth, dusk, burn)
        if name == "west":
            fading, _ = render(.5)
            off, _ = render(0.)
            difference = np.abs(fading.astype(float) - (dusk.astype(float) + burn) / 2)
            if np.quantile(difference, .99) > 1 or not np.array_equal(off, dusk):
                raise ValueError("Wrong fade or stale flare after burnout")
    ctx.release()


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    check(args.apk, args.output)
