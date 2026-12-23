"""Audit the actual offline APK before sending it to an emulator or phone."""
from collections import Counter
from math import isfinite
from pathlib import Path
from struct import Struct
import argparse
import io
import zipfile


def audit(path):
    with zipfile.ZipFile(path) as apk:
        def get(name):
            key = "assets/materials/" + name
            data = apk.read(key)
            assert data, key
            return data

        for name in ("grain", "bough", "relief", "sedge", "spruce", "runner"):
            field = get(name + ".r8")
            assert len(field) == 256 * 256 and max(field) - min(field) > 96, name
            if name == "runner":
                halves = [b"".join(field[i:i+128] for i in range(start, len(field), 256))
                          for start in (0, 128)]
                assert halves[0] != halves[1] and all(min(h) < 16 and max(h) > 220 for h in halves)
        for name in ("aerial_rocks_02", "cliff_side", "grass_ground", "rocky_trail",
                     "snow_01", "snow_03", "rough_wood", "old_stone_wall"):
            image = get(name + ".jpg")
            assert image.startswith(b"\xff\xd8") and image.endswith(b"\xff\xd9"), name
        material = get("valley.filamat")
        for sampler in ("grain", "bough", "patrolShade", "timber", "masonry", "canopy", "trailLight",
                        "meadow", "scree", "cliff", "gravel", "snowpack"):
            assert sampler.encode() + b"\0" in material, sampler
        for retired in (b"sedge\0", b"spruce\0"):
            assert retired not in material, "Foliage samplers must share the bough texture"
        stream = io.BytesIO(apk.read("assets/landscape/chowki7.bin"))
    assert stream.read(4) == b"SDV3"
    elevations = Struct(">8991f").unpack(stream.read(8991 * 4))
    assert all(map(isfinite, elevations)) and max(elevations)-min(elevations) > 45
    for count in (512 * 704, 768 * 1152):
        shade = stream.read(count)
        assert len(shade) == count and min(shade) < 120 and max(shade) == 255
    count = int.from_bytes(stream.read(4), "big")
    layers = Counter()
    triangles = vertices = 0
    vertex = Struct("<fff3xB4x")
    for _ in range(count):
        box = Struct(">6f").unpack(stream.read(24))
        assert all(map(isfinite, box))
        n, k = Struct("<II").unpack(stream.read(8))
        assert 3 <= n <= 65535 and 3 <= k <= 393210 and k % 3 == 0
        layers_seen = set()
        for x, y, z, layer in vertex.iter_unpack(stream.read(vertex.size * n)):
            layers_seen.add(layer)
            assert abs(x - box[0]) <= box[3] and abs(y - box[1]) <= box[4] and abs(z - box[2]) <= box[5]
        assert len(layers_seen) == 1
        layers[layers_seen.pop()] += 1
        assert max(Struct("<%dH" % k).unpack(stream.read(k * 2))) < n
        vertices += n
        triangles += k // 3
    assert not stream.read(1), "Unexpected trailing bytes"
    assert layers == {0: 1, 85: 24, 155: 1, 176: 1, 205: 1, 232: 1, 255: 1}, layers
    return f"{count} batches, {vertices} vertices, {triangles} triangles, all bounds and indices checked"


if __name__ == "__main__":
    if not __debug__:
        raise SystemExit("Run without Python optimization to enable assertions")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    print(audit(parser.parse_args().apk))
