"""Check the southern orbit in an APK and DistantLookTest's uncompressed stills."""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZipFile

import numpy as np
from PIL import Image

from night_assets import read


def terrain(apk):
    with ZipFile(apk) as package, package.open("assets/landscape/pehli.bin") as stream:
        if stream.read(4) != b"SDN1":
            raise ValueError("Expected Pehli Raat terrain")
        stream.seek(81 * 111 * 4 + 512 * 704 + 768 * 1152, 1)
        for _ in range(read(stream, ">I")[0]):
            read(stream, ">q6f")
            n, k = read(stream, "<II")
            vertices = np.frombuffer(stream.read(n * 20), [("p", "<3f"), ("tint", "4u1"), ("uv", "<2u2")])
            stream.read(k * 2)
            yield vertices


def skirt(batches):
    edge = []
    for vertices in batches:
        if vertices["tint"][0, 3] != 85:
            continue
        x, y, z = vertices["p"].T
        # The inner eight metres outside the southern half are reserved for the camera.
        distance = np.maximum.reduce((-x, x - 160, -z, z - 220))
        edge.extend(y[(z >= 134) & (distance <= 8)])
    if not edge:
        raise ValueError("Missing southern ridge feet")
    exposed = np.count_nonzero(np.asarray(edge) >= 0)
    print(f"Exposed ridge vertices in the orbit {exposed}/{len(edge)}, highest {max(edge):.2f} m")
    return exposed == 0


def colours(output):
    def luma(frame):
        with Image.open(output.with_name(f"{output.stem}-{frame}.png")) as image:
            if image.size != (1280, 720) or image.mode != "RGB":
                raise ValueError("Expected DistantLookTest's original PNG stills")
            return np.asarray(image) @ [.2126, .7152, .0722]

    west = luma(1)
    east = luma(90)
    # The old green shelf crossed the western trunk clusters and the eastern
    # snow apron. Keep the foreground stems in shadow and the open snow light.
    roots = west[408:478, 1050:1272].std()
    snow = east[344:369, 800:883].mean()
    # Layer 255, the rooted tree immediately above the left stump, should
    # sit in front of the treeline. Inspect the foliage away from the guard.
    cedar = east[278:322, 210:251].mean()
    stand = east[150:265, 690:760]
    print(f"Western root deviation {roots:.1f}, eastern snow {snow:.1f}, cedar {cedar:.1f}, "
          f"stand {stand.mean():.1f} ± {stand.std():.1f}")
    return roots >= 10 and snow >= 105 and cedar < stand.mean() and stand.std() >= 8


if __name__ == "__main__":
    cli = ArgumentParser(description=__doc__)
    cli.add_argument("apk", type=Path)
    cli.add_argument("output", type=Path, help="Output path passed to night_replay --distant")
    args = cli.parse_args()
    sealed = skirt(terrain(args.apk))
    layered = colours(args.output)
    if not sealed or not layered:
        raise ValueError("Exposed low ridge or lost separation in the southern forest")
