"""N040.25. Probe NightHud's Reach marker against the paired night_flare doorway frames.
This holds the objective constant for the lighting comparison. A live Defend step
can have a different objective. The check does not render Android Canvas glyphs.
"""
from argparse import ArgumentParser
from itertools import product
from pathlib import Path

import numpy as np
from PIL import Image

from chowki_orbit import camera
from night_flare import HEIGHT, VIEWS, WIDTH


def luminance(rgb):
    value = np.asarray(rgb, dtype=float) / 255.
    linear = np.where(value < .04045, value / 12.92, ((value + .055) / 1.055) ** 2.4)
    return linear @ [.2126, .7152, .0722]


def geometry():
    eye, yaw, pitch = VIEWS["door"]
    matrix = camera(eye, yaw, pitch, WIDTH / HEIGHT)

    def project(point):
        clip = matrix @ [*point, 1.]
        if clip[3] <= 0:
            raise ValueError("Objective behind the lens")
        x, y = clip[:2] / clip[3]
        return (1 + x) * WIDTH / 2, (1 - y) * HEIGHT / 2

    # ArmouryPassageTest frame 191. Step.Reach points to ARMOURY (54,96).
    # The Reach marker sits 1.7 metres above the 4 m shelf.
    x, y = project((54., 5.7, 96.))
    scale = min(WIDTH, HEIGHT) / 720.
    if not (53 <= x / scale <= WIDTH / scale - 53 and 147 <= y / scale <= HEIGHT / scale - 170):
        raise ValueError("HUD would switch to the off-screen arrow")
    half, tip = 14 * scale, 18 * scale
    stroke = 3.5 * scale / 2
    # Unproject the entire diamond's bounding rectangle to the shut door.
    # A screen-space bounding box of the projected leaf would overestimate coverage.
    inverse = np.linalg.inv(matrix)
    for u, v in product((x - half - stroke, x + half + stroke), (y - tip - stroke, y + tip + stroke)):
        ray = inverse @ [2 * u / WIDTH - 1, 1 - 2 * v / HEIGHT, 0, 1]
        direction = ray[:3] / ray[3] - eye
        east, up, _ = eye + direction * ((92.116 - eye[2]) / direction[2])
        if not 53.52 < east < 55.08 or not 4.042 < up < 6.49:
            raise ValueError("Marker no longer on the door")
    # FieldLabel.distanceBaseline for this central marker and a generous box
    # for distance '5 m' including backing, independent of local font metrics.
    above = y > 230 * scale and abs(x - WIDTH / 2) < 82 * scale
    baseline = y + (-32 if above else 46) * scale
    top, bottom = baseline - 24 * scale, baseline + 9 * scale
    latch = product((53.665, 53.998), (4.92, 5.25), (92.086, 92.127))
    clearance = min(project(corner)[1] for corner in latch) - max(bottom, y + tip + stroke)
    if clearance < 12 * scale:
        raise ValueError(f"Marker or caption approaches latch at {clearance:.1f}px")
    print(f"Reach marker ({x:.1f}, {y:.1f}) caption baseline={baseline:.1f} latch clearance={clearance:.1f}px")
    rows, cols = np.indices((HEIGHT, WIDTH)) + .5
    diamond = abs(cols - x) / half + abs(rows - y) / tip <= 1.
    caption = (abs(cols - x) <= 32 * scale) & (rows >= top) & (rows <= bottom)
    return diamond, caption


def check(folder):
    # NightHud.gold and FieldLabel.text on the same #c9142228 translucent backing.
    marker, caption = geometry()
    gold, lettering = luminance([255, 202, 104]), luminance([248, 244, 229])
    backing = np.array([20., 34., 40.])
    alpha = 201 / 255
    underlays = []
    for state in ("dusk", "flare"):
        with Image.open(folder / f"door-{state}.png") as image:
            if image.size != (WIDTH, HEIGHT):
                raise ValueError("Use the original night_flare frames")
            pixels = np.asarray(image.convert("RGB"), dtype=float)
        underlays.append(np.mean(pixels[marker] @ [.2126, .7152, .0722]))
        ratios = []
        for region, ink in ((marker, gold), (caption, lettering)):
            panel = alpha * backing + (1 - alpha) * pixels[region]
            ratios.append((ink + .05) / (luminance(panel).max() + .05))
        print(f"{state} minimum marker-to-fill={ratios[0]:.2f}:1, label-to-fill={ratios[1]:.2f}:1")
        if ratios[0] < 3 or ratios[1] < 4.5:
            raise ValueError(f"Indistinct marker or caption at {state}")
    if underlays[1] - underlays[0] < 10:
        raise ValueError("Flare did not brighten the door under the marker")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("views", type=Path, help="Output directory from night_flare.py")
    check(parser.parse_args().views)
