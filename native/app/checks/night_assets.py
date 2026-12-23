"""Verify the scene id table, placements and skeletal buffers of the actual Pehli Raat APK."""
from collections import Counter
from io import BytesIO
from math import isfinite
from pathlib import Path
from struct import Struct
from zipfile import ZipFile
import argparse


def read(stream, layout):
    frame = Struct(layout)
    return frame.unpack(stream.read(frame.size))


def equipment_name(record):
    gun, marker, level = record.partition("+")
    if not gun or (marker and level not in ("1", "2", "3")):
        raise ValueError(f"Invalid equipment record {record!r}")
    return gun, int(level) if marker else 0


def audit(path):
    with ZipFile(path) as apk:
        stream = BytesIO(apk.read("assets/landscape/pehli.bin"))
        assert stream.read(4) == b"SDN1"
        heights = read(stream, ">8991f")
        assert set(heights) == {i / 2 for i in range(9)}
        assert heights[69 * 81 + 40] == 1 and heights[70 * 81 + 40] == .5
        assert heights[48 * 81 + 27] == 4
        for size in (512 * 704, 768 * 1152):
            plane = stream.read(size)
            assert len(plane) == size and min(plane) < 175 and max(plane) == 255
        count, = read(stream, ">I")
        assert 5 <= count <= 112
        # The packed UV selects the fragment branch. A varying code across one
        # triangle would draw strips of unrelated materials between its vertices.
        timber, boards, stone, lime, jute, metal, snow, iron, tread = range(1, 10)
        signal_slate = 10  # .28 in the normalized UV channel
        signal_walls = {230, 231, 232, 233}
        expected = {
            -3: {timber, boards, metal, snow}, -2: {lime, metal, snow, iron}, -1: {stone, iron, tread, signal_slate},
            **{key: {timber, jute, snow, iron} for key in range(200, 203)},
            **{key: {timber, boards, stone, lime, iron} for key in signal_walls},
            **{key: {timber, boards, stone, lime} for key in range(234, 239)},
        }
        ids = set()
        layers = Counter()
        tris = 0
        for _ in range(count):
            key, *box = read(stream, ">q6f")
            if key:
                assert key not in ids
                ids.add(key)
            assert all(map(isfinite, box)) and min(box[3:]) > 0
            n, k = read(stream, "<II")
            assert 3 <= n <= 65535 and 3 <= k <= 393210 and k % 3 == 0
            tris += k // 3
            mesh_layers = set()
            finishes = []
            for x, y, z, layer, u, v in Struct("<3f3xBHH").iter_unpack(stream.read(20 * n)):
                assert all(abs(p - box[i]) <= box[i+3] for i, p in enumerate((x, y, z)))
                mesh_layers.add(layer)
                if key:
                    # Zero-key terrain and foliage retain their own texture coordinates.
                    assert v == (65535 if key in signal_walls else 0), f"Invalid signal tag on {key}"
                if key in expected:
                    finish = round(u / 6553.5)
                    if key == -1 and finish == stone and x > 75:
                        assert layer == 205 and u == 18350 and 77.65 < x < 82.56 and 89.9 < z < 92.78
                        finish = signal_slate
                    else:
                        assert layer == 205 and 0 <= finish <= tread and abs(6553.5*finish - u) <= 1
                    if finish == tread:
                        assert key == -1 and 86.95 < x < 88.25 and 97.47 < z < 98.63 and 4.17 < y < 7.01
                    finishes.append(finish)
                if layer == 155 and 0 <= x <= 160 and 0 <= z <= 220:
                    assert abs(y - max(0, min(4, (142.5 - z) / 6))) < 1e-5
            assert len(mesh_layers) == 1
            layer = mesh_layers.pop()
            if key == 203:
                assert layer == 219
            if key in {211, 214, 215, 219, 220, 221, 222}:
                assert layer == 216
            layers[layer] += 1
            indices = read(stream, f"<{k}H")
            assert max(indices) < n
            if key in expected:
                assert expected[key].issubset({finishes[i] for i in indices}), f"Missing materials on {key}"
                if key == -1:
                    assert sum(finishes[i] == tread for i in indices) == 12 * 6 * 6
                    assert sum(finishes[i] == signal_slate for i in indices) == 22 * 22 * 3
                for i in range(0, k, 3):
                    a, b, c = indices[i:i+3]
                    assert finishes[a] == finishes[b] == finishes[c], f"Blended material codes on {key}"
        assert expected.keys() <= ids
        assert not stream.read(1)
        assert {-3, -2, -1, 200, 201, 202, 215, 230, 237, 240, 10303, 10304, 10314, 10315} <= ids
        assert 10310 not in ids and sum(key >= 10000 for key in ids) == 25
        assert {0, 85, 153, 155, 176, 205, 216, 219, 232, 255} == layers.keys()
        assert layers[153] == 1
        assert layers[85] == 24 and layers[232] >= 9
        for material in ("patrol", "shot"):
            assert len(apk.read(f"assets/materials/{material}.filamat")) > 1024
        for name in ("snow_01", "snow_03"):
            assert apk.read("assets/materials/" + name + ".jpg").startswith(b"\xff\xd8")
        parts = [name for name in apk.namelist() if name.startswith("assets/patrol/") and name.endswith(".bin")]
        kit = {"ruck1", "ruck2", "ruck3"}
        assert len(parts) == 16 and kit <= {Path(name).stem for name in parts}
        worn_vertices = worn_triangles = 0
        for part in parts:
            name = Path(part).stem
            data = BytesIO(apk.read(part))
            assert data.read(4) == b"SDA1"
            joints, n, k = read(data, ">III")
            assert joints == 69 and 3 <= n <= 65535 and 3 <= k <= 393210 and k % 3 == 0
            pack = name in kit
            if pack or name == "soldier":
                worn_vertices += n
                worn_triangles += k // 3
            if name == "soldier":
                expected_roles = {240, 208}
            elif name == "sentry":
                expected_roles = {255, 176}
            elif name in ("insas", "ak", "pistol"):
                expected_roles = {128, 120}
            elif name in ("lmg", "sniper"):
                expected_roles = {128, 124, 112}
            elif name == "shotgun":
                expected_roles = {128, 112}
            else:
                expected_roles = {192 if pack else 128}
            roles = []
            for x, y, z, alpha, *skin in Struct("<3f3xB4B4H").iter_unpack(data.read(n * 28)):
                assert all(map(isfinite, (x, y, z))) and sum(skin[4:]) == 65535
                assert alpha in expected_roles, (name, alpha)
                roles.append(alpha)
                if alpha in (240, 208, 255, 176):
                    assert max(skin[:4]) < joints - 1, (name, alpha)
                elif pack:
                    assert {j for j, w in zip(skin[:4], skin[4:]) if w} <= {2, 3}
                else:
                    assert skin[:4] == [joints - 1, 0, 0, 0] and skin[4:] == [65535, 0, 0, 0]
            assert len(roles) == n and set(roles) == expected_roles, name
            faces = read(data, f"<{k}H")
            assert max(faces) < n and not data.read(1)
            if 120 in expected_roles:
                assert roles.count(120) >= 64
            if 124 in expected_roles:
                assert roles.count(124) >= 24
            if 112 in expected_roles:
                assert 32 <= roles.count(112) <= 1100
            if 128 in expected_roles:
                assert all(roles[a] == roles[b] == roles[c] for a, b, c in
                           zip(faces[0::3], faces[1::3], faces[2::3]))
            if name in ("soldier", "sentry"):
                # Keep faces homogeneous when COLOR.a selects clothing and gear.
                assert roles == sorted(roles, reverse=True)
                counts = Counter()
                for a, b, c in zip(faces[0::3], faces[1::3], faces[2::3]):
                    assert roles[a] == roles[b] == roles[c], f"Mixed {name} material roles"
                    counts[roles[a]] += 1
                if name == "soldier":
                    assert counts[240] > 0 and 0 < counts[208] <= 95 and k // 3 <= 14000
                else:
                    assert counts[255] > 0 and 0 < counts[176] <= 512 and k // 3 <= 15000
        assert worn_vertices <= 65535 and worn_triangles <= 18000
        return f"{count} landscape batches, {tris} triangles, {len(parts)} separate patrol meshes"


if __name__ == "__main__":
    if not __debug__:
        raise SystemExit("Run without Python optimization to enable assertions")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    print(audit(parser.parse_args().apk))
