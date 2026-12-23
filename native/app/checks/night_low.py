"""Check both boots, the skinned soldier and INSAS across the snow incline."""
import argparse
from pathlib import Path
from zipfile import ZipFile

import numpy as np

from night_rail_contact import rig
from night_stair_feet import boots


def snow(z):
    return np.clip((142.5 - z) / 6., 0., 4.)


def check(apk, trace):
    soldier, soles = boots(apk)
    weapon, _ = rig(apk, "insas")
    data = np.fromfile(trace, dtype=">f").astype(float)
    angles = np.pi * np.array([0., 1., .5, -.5, .25, -.75])
    # Six full crossings and two sweeps of the low elbow at the lower break.
    z = np.r_[np.tile(np.linspace(118., 143., 101), len(angles)),
              np.tile(np.linspace(142.3, 142.7, 9), 2)]
    headings = np.r_[np.repeat(angles, 101), np.repeat([-.25 * np.pi, .75 * np.pi], 9)]
    records = data.reshape(len(z), 7 + 69 * 16)
    expected = np.column_stack([np.full_like(z, 80.), z, snow(z), headings])
    if not np.isfinite(records).all() or not np.allclose(
            records[:, [0, 1, 2, 4]], expected, rtol=0, atol=1e-5):
        raise ValueError("Incomplete or invalid snow crossing")
    if np.any((records[:, 5:7] < 0.) | (records[:, 5:7] > .045)):
        raise ValueError("Toe outside the contact range")
    heights = records[:, 3]
    if np.any((heights < .30) | (heights > .50)):
        raise ValueError("Head outside the prone envelope")
    clearances = []
    for row in records:
        joints = row[7:].reshape(69, 4, 4).transpose(0, 2, 1)
        body, gun = soldier(joints), weapon(joints)
        if np.ptp(gun[:, 0:3], axis=0).max() < .5 or np.max(
                abs(body[:, [0, 2]] - row[:2])) > 1.5:
            raise ValueError("Missing rifle or misplaced soldier")
        gaps = body[:, 1] - snow(body[:, 2])
        clearances.append([gaps.min(), (gun[:, 1] - snow(gun[:, 2])).min(),
                           *(gaps[ids].min() for ids, _ in soles)])
    mm = np.array(clearances) * 1000.
    print(f"{len(mm)} prone poses, minimum body and rifle clearance "
          f"{mm[:, 0].min():.2f} and {mm[:, 1].min():.2f} mm, "
          f"boot support {mm[:, 2:].min():.2f} to {mm[:, 2:].max():.2f} mm")
    return bool(mm[:, 0].min() < -2 or mm[:, 1].min() < 30 or mm[:, 2:].max() > 8)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("trace", type=Path)
    args = parser.parse_args()
    with ZipFile(args.apk) as package:
        raise SystemExit(int(check(package, args.trace)))
