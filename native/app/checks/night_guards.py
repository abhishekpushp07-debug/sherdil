"""Optional guard masks for the two close combat and optical route tests."""
from struct import unpack_from
from zlib import crc32

import moderngl as gl
import numpy as np


def guard_tiles(trace, limit):
    path = trace.with_name(trace.stem + "-guards.bin")
    if not path.exists():
        return None
    stride = 16 + 128 * 56
    if not 1 <= limit <= 210:
        raise ValueError("Unexpected guard frame count")
    size = 8 + stride * limit
    with path.open("rb") as stream:
        payload = stream.read(size + 1)
    if len(payload) != size or payload[:4] != b"SGR1":
        raise ValueError("Invalid guard shadow recording")
    checksum = 0
    with trace.open("rb") as stream:
        while block := stream.read(65536):
            checksum = crc32(block, checksum)
    if unpack_from(">I", payload, size - 4)[0] != checksum:
        raise ValueError("Guard masks belong to another recording")
    frames = []
    for i in range(limit):
        start = 4 + i * stride
        boots = unpack_from(">4f", payload, start)
        tiles = payload[start + 16:start + stride]
        ink = np.frombuffer(tiles, np.uint8).reshape(56, 2, 64)
        for slot in range(2):
            x, z = boots[slot * 2:slot * 2 + 2]
            present = (x, z) != (-500., -500.)
            if present and not (0 < x <= 160 and 0 <= z <= 220 and boots[0] > 0):
                raise ValueError(f"Invalid guard position at frame {i+1}")
            if present != bool(ink[:, slot].any()):
                raise ValueError(f"Stale or missing guard shadow at frame {i+1}")
        frames.append((boots, tiles))
    return frames


def bind_guard_atlas(ctx, ground, textures):
    atlas = ctx.texture((128, 168), 1)
    atlas.repeat_x = atlas.repeat_y = False
    atlas.filter = (gl.LINEAR, gl.LINEAR)
    atlas.use(ground["materialParams_patrolShade"].value)
    textures["patrolShade"].release()
    textures["patrolShade"] = atlas
