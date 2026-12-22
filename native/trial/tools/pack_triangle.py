"""Regenerate the trial mesh with python3 native/trial/tools/pack_triangle.py.

Little-endian layout: 387 float3 + RGBA8 vertices, then 1155 unsigned short
indices. The first three entries in each section belong to the triangle.
"""

from math import cos, pi, sin, sqrt
from pathlib import Path
from struct import pack, unpack


def f32(x):
    # Preserve the original Kotlin Float rounding before multiplying coordinates.
    return unpack("<f", pack("<f", x))[0]


def pack_mesh():
    vertices = bytearray()
    indices = bytearray(pack("<3H", 0, 1, 2))

    def vertex(x, y, r, g, b):
        vertices.extend(pack("<3f4B", x, y, 0, r, g, b, 255))

    radius = f32(0.72)
    half_width = radius * f32(sqrt(3)) / 2
    vertex(0, radius, 255, 0, 0)
    vertex(-half_width, -radius / 2, 0, 255, 0)
    vertex(half_width, -radius / 2, 0, 0, 255)

    segments = 192
    radii = f32(0.834), f32(0.846)
    for i in range(segments):
        angle = 2 * pi * i / segments
        x, y = f32(cos(angle)), f32(sin(angle))
        for radius in radii:
            vertex(x * radius, y * radius, 112, 174, 202)
        a = 3 + 2 * i
        b = 3 + 2 * ((i + 1) % segments)
        indices.extend(pack("<6H", a, a + 1, b + 1, a, b + 1, b))
    return vertices + indices


if __name__ == "__main__":
    output = Path(__file__).resolve().parents[1] / "src/main/assets/meshes/triangle.bin"
    output.parent.mkdir(parents=True, exist_ok=True)
    data = pack_mesh()
    assert len(data) == 8502
    print(f"meshes/triangle.bin bytes={output.write_bytes(data)}")
