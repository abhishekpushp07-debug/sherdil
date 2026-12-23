"""Fixed probes of the real NightVistaTest opening cameras. No aesthetic score."""
from argparse import ArgumentParser
from pathlib import Path

import numpy as np
from PIL import Image


# Sky, west-facing snow, shaded rock, wheel mark, adjacent snow. Coordinates in
# the 720-high host frames, before Android adds controls and objective markers.
PROBES = {
    "1280-335": ((945, 67), (902, 175), (920, 220), (799, 587), (875, 589)),
    "864-328": ((792, 44), (752, 137), (769, 181), (513, 623), (622, 574)),
}


def inspect(directory):
    for camera, points in PROBES.items():
        with Image.open(directory / f"view-{camera}.png") as image:
            if image.size != (int(camera.split("-")[0]), 720):
                raise ValueError(f"Wrong dimensions for {camera}")
            rgb = np.asarray(image.convert("RGB"))
        crops = np.stack([rgb[y-8:y+8, x-8:x+8] for x, y in points])
        luma = crops @ np.array([.2126, .7152, .0722])
        values = luma.mean(axis=(1, 2))
        sky, sun, shadow, wheel, snow = values
        print(camera, "sky, sun, shadow, wheel, bank", values.round(1),
              "local standard deviations", luma.std(axis=(1, 2)).round(1))
        if min(sun - sky, sun - shadow) < 40 or snow - wheel < 18:
            raise ValueError(f"Lost separation at {camera}")
        # A flat white cap, featureless shadow or uniformly tinted track
        # must fail even when the means still sort in the expected order.
        if np.min(luma[1:].std(axis=(1, 2))) < 4 or np.mean(luma[1] >= 248) > .05:
            raise ValueError(f"Flat or clipped surface at {camera}")
        if np.mean(crops[1, :, :, 0]) <= np.mean(crops[1, :, :, 2]):
            raise ValueError(f"Missing dusk light on the west face at {camera}")


if __name__ == "__main__":
    cli = ArgumentParser(description=__doc__)
    cli.add_argument("views", type=Path)
    inspect(cli.parse_args().views)
