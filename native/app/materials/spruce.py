"""Bake a distant fir silhouette. Linear R8, tip at the top, root at (0.5, 1)."""
from math import hypot, sqrt
from pathlib import Path
from random import Random


def spruce():
    uniform = Random(1623).uniform
    mask = bytearray(256 * 256)

    def shoot(x, y, dx, dy, radius, value=255):
        steps = max(1, round(hypot(dx, dy)))
        for i in range(steps + 1):
            t = i / steps
            r = round(radius * (1 - t))
            cx, cy = round(x + t * dx), round(y + t * dy)
            for offset in range(-r, r + 1):
                if 0 <= cy + offset < 256:
                    span = int(sqrt(r * r - offset * offset))
                    lo, hi = max(0, cx - span), min(256, cx + span + 1)
                    if lo < hi:
                        row = 256 * (cy + offset)
                        mask[row + lo:row + hi] = bytes([value]) * (hi - lo)

    shoot(128, 256, -2, -254, 13)
    for i in range(32):
        side = 1 if i % 2 else -1
        y = 8 + i * 5.65 + uniform(-2.8, 2.8)
        width = (y / 173) ** .73 * uniform(53, 118)
        fall = width * uniform(.05, .37)
        shoot(127, y, side * width, fall, 3 + .046 * width, 194)
        for k in range(9):
            along = uniform(.05, .89)
            x = 127 + side * along * width
            tip = y + fall * along
            length = width * uniform(.08, .25)
            # Drooping outer branchlets and shorter upturned tips.
            shoot(x, tip, side * length * .68, length, 1 + length * .2, 177)
            shoot(x, tip, side * length * .87, -length * .41, 1 + length * .15, 253)
    return mask


if __name__ == "__main__":
    (Path(__file__).resolve().parents[1] / "src/main/assets/materials/spruce.r8").write_bytes(spruce())
