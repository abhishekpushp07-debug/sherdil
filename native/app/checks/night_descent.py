"""Check the skinned boots in the four SignalDescentPoseTest stair exits."""
import argparse
from pathlib import Path
from zipfile import ZipFile

import numpy as np

from night_pack_fit import contacts
from night_stair_feet import NON_LEG, boards, boots, poses


def check(apk, current, reference):
    skin, soles = boots(apk)
    wood = boards(apk)
    before = list(poses(reference, 72))
    after = list(poses(current, 72))
    failed = False
    for start in range(0, 72, 18):
        jump = peak = slide = 0.
        gaps, strikes = [], 0
        previous = None
        for frame in range(start, start + 18):
            state, pose = after[frame]
            old_state, old_pose = before[frame]
            x, _, rise, _ = state
            if state != old_state or not np.array_equal(pose[NON_LEG], old_pose[NON_LEG]):
                raise ValueError(f"Changed route, equipment or upper body at {frame + 1}")
            if not np.isfinite(pose).all():
                raise ValueError(f"Invalid pose at {frame + 1}")
            if x > 89.40:
                if not np.array_equal(pose, old_pose):
                    raise ValueError(f"Changed gait beyond the exit at {frame + 1}")
                continue
            points = skin(pose)
            pair = [points[ids] for ids, _ in soles]
            if previous is not None:
                for foot, (_, faces) in enumerate(soles):
                    old, new = previous[foot], pair[foot]
                    delta = new - old
                    # A large backward step can pass right through a board
                    # while clearing it at both recorded poses.
                    for sample in range(1, 11):
                        strikes += int(bool(contacts(old + delta * (sample / 10), faces, wood)))
                    if rise == .0:
                        travel = np.linalg.norm(delta, axis=1).max()
                        peak = max(peak, travel)
                        if frame == start + 2:
                            jump = max(jump, travel)
                        planted = (old[:, 1] <= 4.01) & (new[:, 1] <= 4.01)
                        slide = max(slide, np.linalg.norm(delta[planted][:, [0, 2]], axis=1).max(initial=0.))
            if frame == start + 2:
                if abs(x - 88.2) > .001 or rise != .0 or after[frame - 1][0][2] <= .0:
                    raise ValueError(f"Missing touchdown at {frame + 1}")
                # It must be the right foot that first takes weight on the snow.
                gaps.append(pair[1][:, 1].min() - 4.)
            elif rise == .0:
                gaps.append(min(p[:, 1].min() for p in pair) - 4.)
            previous = pair
        print(f"Exit {start // 18 + 1} in mm, touchdown {jump * 1000:.1f}, swing {peak * 1000:.1f}, "
              f"slide {slide * 1000:.1f}, support {min(gaps) * 1000:.1f} to {max(gaps) * 1000:.1f}, "
              f"{strikes} boot strikes")
        failed |= bool(strikes or jump > .20 or peak > .41 or slide > .03 or
                       min(gaps) < -.008 or max(gaps) > .03 or abs(gaps[0]) > .02)
    return failed


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("recording", type=Path)
    parser.add_argument("--reference", type=Path, required=True)
    args = parser.parse_args()
    with ZipFile(args.apk) as package:
        raise SystemExit(int(check(package, args.recording, args.reference)))
