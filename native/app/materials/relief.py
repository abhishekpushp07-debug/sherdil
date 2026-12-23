"""Periodic R8 micro-relief of a fractured mountain face under a low western sun."""
from math import floor, sqrt
from pathlib import Path
from random import Random

N = 256


def lattice(rng, n):
    height = [rng.uniform(-1, 1) for _ in range(n*n)]

    def sample(x, y):
        x, y = x * n, y * n
        ix, iy = floor(x), floor(y)
        u, v = x-ix, y-iy
        u *= u*(3-2*u)
        v *= v*(3-2*v)
        a, b = iy % n * n, (iy+1) % n * n
        c, d = ix % n, (ix+1) % n
        return ((1-u) * height[a+c] + u * height[a+d]) * (1-v) + ((1-u) * height[b+c] + u * height[b+d]) * v
    return sample


def relief():
    rng = Random(2027004)
    warp, cross = lattice(rng, 4), lattice(rng, 6)
    beds = [lattice(rng, 4 << i) for i in range(6)]

    def height(x, y):
        # Fracture at progressively finer scales, advect small faults along older ones.
        x += .073*warp(x, y)
        y += .052*cross(x, y)
        value, weight = 0, 1
        for field in beds:
            n = field(x, y)
            value += weight*(1-abs(n))
            x, y = x + .042*n*weight, y + .026*abs(n)*weight
            weight *= .56
        return value

    surface = [height(x/N, y/N) for y in range(N) for x in range(N)]
    shade = bytearray()
    for y in range(N):
        for x in range(N):
            def h(i, j):
                return surface[(y+j) % N * N + (x+i) % N]
            dx = (h(1, 0)-h(-1, 0))*5
            dy = (h(0, 1)-h(0, -1))*5
            sun = (dx - .41*dy) / sqrt(dx*dx + dy*dy + .21)
            hollow = max(0, h(-4, 1)+h(4, -1)-2*h(0, 0))
            shade.append(max(0, min(255, round(133 + 96*sun - 39*hollow))))
    return shade


if __name__ == "__main__":
    data = relief()
    assert len(data) == N*N and min(data) < 20 and max(data) > 220
    (Path(__file__).resolve().parents[1] / "src/main/assets/materials/relief.r8").write_bytes(data)
