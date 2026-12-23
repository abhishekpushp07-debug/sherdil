"""Bake a seamless 256 x 256 R8 table of correlated terrain samples."""
from pathlib import Path
from random import Random


def octave(side, rng):
    grid = [2 * rng.random() - 1 for _ in range(side * side)]
    def axis(i):
        base, f = divmod(i * side, 256)
        f /= 256
        return base, (base + 1) % side, f * f * (3 - 2 * f)

    axes = [axis(i) for i in range(256)]
    for a, b, y in axes:
        for c, d, x in axes:
            top = (1 - x) * grid[a * side + c] + x * grid[a * side + d]
            bottom = (1 - x) * grid[b * side + c] + x * grid[b * side + d]
            yield top + (bottom - top) * y


if __name__ == "__main__":
    rng = Random(77)
    fields = [octave(2 ** i, rng) for i in range(2, 9)]
    weights = [0.72 ** i for i in range(len(fields))]
    data = bytearray()
    for row in zip(*fields):
        height = sum(a * b for a, b in zip(row, weights))
        data.append(min(255, max(0, round(127.5 + height * 54))))
    (Path(__file__).resolve().parents[1] / "src/main/assets/materials/grain.r8").write_bytes(data)
