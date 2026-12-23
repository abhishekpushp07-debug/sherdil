"""Follow the INSAS into low ready after the kill on the first signal stair."""
import argparse
from pathlib import Path
from zipfile import ZipFile

import numpy as np

from night_rail_contact import intersections, joints, obstacles, rig, route
from night_stair_feet import NON_LEG


def hand_error(pose):
    # Socket.PALM_R is 32 mm inward and 615 mm down from UPPER_ARM_R.
    # In the sculpted bind the arm points 45 degrees out. Mirror for the left.
    unit = np.sqrt(.5)
    palm = np.array([.177 + (.615 - .032) * unit, 1.39 - (.615 + .032) * unit, .008, 1.])
    right = pose[9] @ palm
    left = pose[32] @ (palm * [-1, 1, 1, 1])
    gun = pose[-1]
    return max(np.linalg.norm(right - gun[:, 3]), np.linalg.norm(left - gun @ [0, .07, -.34, 1]))


def check(package, recording, reference, stair_legs=False):
    with ZipFile(package) as apk:
        skin, faces = rig(apk, "insas")
        scene = obstacles(apk)
    prior = list(route(reference))
    turns, travel, errors = [], [], []
    contacts = 0
    for frame, position, player in route(recording):
        _, before, original = prior[frame - 1]
        same = player == original
        if stair_legs and (251 <= frame <= 259 or 310 <= frame <= 314):
            same = np.array_equal(joints(player)[NON_LEG], joints(original)[NON_LEG])
        if position != before or (not 255 < frame < 264 and not same):
            raise ValueError(f"Changed route, shot or pose outside the release at {frame}")
        if not 255 <= frame <= 264:
            continue
        pose = joints(player)
        if not np.isfinite(pose).all():
            raise ValueError(f"Invalid joint transform at frame {frame}")
        errors.append(hand_error(pose))
        rotation = pose[-1, :3, :3]
        tip = pose[-1] @ [0, .09, -.67, 1]
        points = skin(pose)
        if frame != 255:
            cosine = (np.trace(previous.T @ rotation) - 1) / 2
            turns.append(np.degrees(np.arccos(np.clip(cosine, -1, 1))))
            travel.append(np.linalg.norm(tip - last_tip))
            # Each interval includes the new pose and nine intermediate samples.
            for step in range(1, 11):
                p = last + (points - last) * (step / 10)
                bounds = p.min(axis=0), p.max(axis=0)
                contacts += sum(intersections(p, faces, bounds, scene[side]) for side in ("north", "south"))
        previous, last_tip, last = rotation, tip, points
    print("Original path, shot at frame 255 and settled pose at frame 264 preserved")
    print(f"Peak rotation {max(turns):.3f} degrees, peak travel {max(travel):.3f} m, "
          f"second flash tick {travel[0]:.3f} m")
    print(f"Peak palm gap {max(errors) * 1000:.3f} mm, rail contacts in 90 samples {contacts}")
    # In the second visible flash tick the original shot is still on screen.
    return int(max(turns) > 12 or max(travel) > .21 or travel[0] > .16 or max(errors) > .001 or contacts > 0)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("package", type=Path)
    parser.add_argument("recording", type=Path)
    parser.add_argument("--reference", required=True, type=Path, help="Loaded route before the release change")
    parser.add_argument("--stair-legs", action="store_true",
                        help="Allow only the leg changes checked separately by night_stair_feet.py")
    args = parser.parse_args()
    raise SystemExit(check(args.package, args.recording, args.reference, args.stair_legs))
