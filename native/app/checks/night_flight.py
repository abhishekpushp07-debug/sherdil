"""Sweep both boots over all twelve boards, including a turn to aim mid-flight."""
import argparse
from pathlib import Path
from zipfile import ZipFile

import numpy as np

from night_pack_fit import contacts
from night_rail_contact import obstacles
from night_stair_feet import NON_LEG, boards, boots, poses


def check(apk, current, reference):
    skin, soles = boots(apk)
    wood = boards(apk)
    scene = obstacles(apk)
    rails = np.concatenate((scene["north"], scene["south"]))
    before, after = list(poses(reference, 240)), list(poses(current, 240))
    failed = False
    for start in range(0, 240, 60):
        previous = None
        hits = samples = touches = railing = 0
        gaps = []
        for tick in range(60):
            frame = start + tick
            state, pose = after[frame]
            original, old = before[frame]
            x, _, rise, _ = state
            if state != original or not np.array_equal(pose[NON_LEG], old[NON_LEG]):
                raise ValueError(f"Changed path, equipment or upper body at {frame + 1}")
            if not np.isfinite(pose).all() or abs(rise - (59 - tick) * .05) > .001 or abs(x + .4 * rise - 88.2) > .001:
                raise ValueError(f"Invalid descent at {frame + 1}")
            if tick >= 57 and not np.array_equal(pose, old):
                raise ValueError(f"Changed the ground transition at {frame + 1}")
            points = skin(pose)
            pair = [points[ids] for ids, _ in soles]
            for fraction in ((.25, .50, .75, 1.) if previous is not None else (1.,)):
                boots_now = pair if fraction == 1. else [
                    a + fraction * (b - a) for a, b in zip(previous, pair)
                ]
                for foot, (_, faces) in enumerate(soles):
                    points_now = boots_now[foot]
                    if contacts(points_now, faces, wood):
                        if fraction == 1.:
                            hits += 1
                        else:
                            samples += 1
                    railing += int(bool(contacts(points_now, faces, rails)))
                left, right = boots_now
                if left[:, 1].min() <= right[:, 1].max() and right[:, 1].min() <= left[:, 1].max():
                    touches += int(bool(contacts(left, soles[0][1], right[soles[1][1]])))
            # Treads are 18 cm deep. The planted foot alternates every
            # five ticks once the initial roof stride has transferred.
            if tick >= 3:
                level = 12 - tick // 5
                sole = pair[1 - level % 2]
                tread = abs(sole[:, 0] - (88.25 - .10 * level)) < .09
                gaps.append(sole[tread, 1].min(initial=np.inf) - (4. + .25 * level))
            previous = pair
        print(f"Flight {start // 60 + 1}, {hits} board strikes, {samples} between ticks, "
              f"{touches} boot overlaps, {railing} rail strikes, "
              f"support range {min(gaps) * 1000:.1f} to {max(gaps) * 1000:.1f} mm")
        failed |= bool(hits or samples or touches or railing or min(gaps) < -.008 or max(gaps) > .008)
    return failed


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("recording", type=Path)
    parser.add_argument("--reference", type=Path, required=True)
    args = parser.parse_args()
    with ZipFile(args.apk) as package:
        raise SystemExit(int(check(package, args.recording, args.reference)))
