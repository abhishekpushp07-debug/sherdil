"""Bake one cedar fan into a linear R8 coverage map, stem at (0, 0.5)."""
from math import cos, hypot, sin, sqrt
from pathlib import Path
from random import Random

SIZE = 256
SAMPLES = 3
SIDE = SIZE * SAMPLES


def bough():
    uniform = Random(1612).uniform
    mask = bytearray(SIDE * SIDE)

    def stroke(x, y, dx, dy, radius, tip):
        # Stamp tapered shoots at subpixel intervals before box filtering.
        steps = max(1, round(hypot(dx, dy) * SAMPLES))
        for i in range(steps + 1):
            t = i / steps
            cx, cy = round((x + dx * t) * SAMPLES), round((y + dy * t) * SAMPLES)
            r = (radius + (tip - radius) * t) * SAMPLES
            for j in range(-int(r), int(r) + 1):
                if 0 <= cy + j < SIDE:
                    w = int(sqrt(r * r - j * j))
                    left, right = max(0, cx - w), min(SIDE, cx + w + 1)
                    if left < right:
                        row = (cy + j) * SIDE
                        mask[row + left:row + right] = b'\1' * (right - left)

    def spray(x, y, angle, length):
        dx, dy = length * cos(angle), length * sin(angle)
        stroke(x, y, dx, dy, 1.6, .55)
        for i in range(6):
            t = (i + uniform(.25, 1)) / 6
            # Rosettes of short needles along each terminal shoot.
            for j in range(6):
                a = angle + uniform(-1.27, 1.27)
                size = uniform(4, 10)
                stroke(x + dx * t, y + dy * t, size * cos(a), size * sin(a), .9, .19)

    x, y = 0, 128
    for i in range(15):
        dx, dy = (i + 1) * 16 + uniform(-5, 5) - x, uniform(-2, 2)
        stroke(x, y, dx, dy, 7 - .37 * i, 6.63 - .37 * i)
        x, y = x + dx, y + dy
        if i >= 13:
            spray(x, y, uniform(-.34, .34), 243 - x)
            continue
        side = 1 if i % 2 else -1
        reach = min(1, .6 + x / 91, (239 - x) / 120)
        width = reach * uniform(44, 99)
        forward = reach * uniform(46, 81)
        px, py = x, y
        for k in range(5):
            # Shoots sweep first away from the spine, then toward the tip.
            vx, vy = forward * (.12 + .04 * k), side * width * (.26 - .03 * k)
            stroke(px, py, vx, vy, 3 - .38 * k, 2.62 - .38 * k)
            px, py = px + vx, py + vy
            for turn in (-1, 1):
                angle = side * (uniform(.63, 1.06) + .59 * turn - .09 * k)
                spray(px, py, angle, uniform(11, 23) * reach)
            if k == 4:
                spray(px, py, side * uniform(.21, .68), 34 * reach)

    data = bytearray()
    for y in range(0, SIDE, SAMPLES):
        for x in range(0, SIDE, SAMPLES):
            count = 0
            for row in range(y * SIDE + x, (y + SAMPLES) * SIDE + x, SIDE):
                count += sum(mask[row:row + SAMPLES])
            data.append(round(count * 255 / SAMPLES ** 2))
    return data


if __name__ == "__main__":
    (Path(__file__).resolve().parents[1] / "src/main/assets/materials/bough.r8").write_bytes(bough())
