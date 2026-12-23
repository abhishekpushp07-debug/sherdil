"""Measure a planted boot's horizontal travel while the torso turns on the signal stair."""
import argparse
from pathlib import Path
from zipfile import ZipFile

import numpy as np

from night_stair_feet import boots, poses


def pivot(steps):
    # The middle ten treads each have five consecutive poses. The roof
    # transfer and final step to snow are checked separately.
    support, swing = [], []
    for tick in range(6, 56):
        level = 12 - (tick - 1) // 5
        if tick > 6:
            swing.append(max(np.linalg.norm(b - a, axis=1).max()
                             for a, b in zip(steps[tick - 2], steps[tick - 1])))
        if (tick - 1) % 5 == 0:
            continue
        side = 1 - level % 2
        old, new = steps[tick - 2][side], steps[tick - 1][side]

        def touching(boot):
            return ((abs(boot[:, 0] - (88.25 - .10 * level)) < .090) &
                    (abs(boot[:, 1] - (4. + .25 * level)) < .010))

        # Follow the same lugs on both ticks so a heel roll cannot look like slip.
        planted = touching(old) & touching(new)
        if not planted.any():
            raise ValueError(f"No continuous support on tread {level} at tick {tick}")
        travel = np.linalg.norm((new - old)[planted][:, [0, 2]], axis=1)
        support.append((travel.max(), tick))
    worst, tick = max(support)
    print(f"{len(support)} contacts, planted travel {worst * 1000:.1f} mm at tick {tick}, "
          f"peak swing {max(swing) * 1000:.1f} mm")
    return bool(worst > .040 or max(swing) > .31)


def check(apk, tape):
    skin, soles = boots(apk)
    phases = []
    failed = False
    for index, ((x, _, rise, _), pose) in enumerate(poses(tape, 240)):
        tick = index % 60 + 1
        if abs(rise - (60 - tick) * .05) > .001 or abs(x + .4 * rise - 88.2) > .001:
            raise ValueError("Unexpected stair route")
        points = skin(pose)
        if not np.isfinite(points).all():
            raise ValueError("Invalid skin")
        phases.append([points[ids] for ids, _ in soles])
        if tick == 60:
            failed |= pivot(phases)
            phases.clear()
    return failed


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("recording", type=Path)
    args = parser.parse_args()
    with ZipFile(args.apk) as package:
        raise SystemExit(int(check(package, args.recording)))
