"""Original felt runner. Two 128 x 256 dye masks share one 256 x 256 plane."""
from math import atan2, cos, hypot, pi, sin
from pathlib import Path
from random import Random

INDIGO, MADDER, HONEY, WOOL = (4, 2), (248, 4), (219, 127), (72, 245)


def flower(x, y, r):
    """Eight lobes with a second row of petals turned half a step."""
    angle = atan2(y, x)
    radius = hypot(x, y) / r
    petal = cos(8 * angle)
    edge = radius - .145 * petal
    if radius < .075:
        return WOOL
    if radius < .18:
        return MADDER
    if radius + .085 * petal < .34:
        return HONEY
    if radius + .085 * petal < .42:
        return INDIGO
    if edge < .73:
        return WOOL if abs(sin(4 * angle)) < .17 else MADDER
    if edge < .81:
        return HONEY
    if edge < .95:
        return INDIGO


def stitch(x, y):
    # The border follows the long grain, turning at a mitred corner.
    edge = min(128 - x, 256 - y)
    if edge < 3:
        return INDIGO
    if edge < 5 or 24 < edge < 26:
        return HONEY
    if edge < 8 or 21 < edge <= 24:
        return MADDER
    if edge < 21:
        along = (y if x + 128 > y else x) * pi / 16
        stem = abs(edge - 14.5 - 3.6 * sin(along))
        if stem < 1 or (stem < 4 and abs(cos(along)) < .32):
            return WOOL
        return INDIGO
    if edge < 29:
        return INDIGO
    # Half rosettes join along both axes. Between them, link pairs of
    # small buds with bent stems and gold leaves on the red field.
    radial = hypot(x, y)
    if radial < 83:
        return flower(x, y, 84) or HONEY
    if radial < 89:
        return INDIGO
    length = hypot(x, y - 172)
    if length < 46:
        return flower(x, y - 172, 46) or HONEY
    if length < 51:
        return INDIGO
    for u, v, r in ((74, 85, 21), (73, 202, 19), (19, 107, 13), (85, 24, 11)):
        if abs(x - u) < r and abs(y - v) < r:
            bud = flower(x - u, y - v, r)
            if bud:
                return bud
    branch = x - 65 - 12 * sin((y - 90) * pi / 72)
    if 89 < y < 195:
        if abs(branch) < 1.6:
            return HONEY
        leaf = (y + 1.15 * branch) % 27 - 13.5
        if ((abs(branch) - 7) / 6) ** 2 + (leaf / 6) ** 2 < 1:
            return INDIGO
    return MADDER


def runner():
    plane = bytearray(256 * 256)
    wear = Random(7191)
    for j in range(256):
        for i in range(128):
            a = b = 0
            # A little irregularity in the stitch and a box filter before mip generation.
            dx, dy = wear.uniform(-.28, .28), wear.uniform(-.28, .28)
            for u in (.25, .75):
                for v in (.25, .75):
                    red, pale = stitch(i + dx + u, j + dy + v)
                    a += red
                    b += pale
            plane[j * 256 + i] = a // 4
            plane[j * 256 + i + 128] = b // 4
    return plane


if __name__ == "__main__":
    (Path(__file__).resolve().parents[1] / "src/main/assets/materials/runner.r8").write_bytes(runner())
