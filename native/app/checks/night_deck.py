"""Probe visible treads, basket and moving deck shadow in the recorded courtyard take."""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZipFile

import moderngl as gl
import numpy as np

from chowki_orbit import camera, landscape
from night_assets import read
from night_replay import cloth, rig_mesh


def climb(tape, frames=135):
    with tape.open("rb") as f:
        for frame in range(1, frames+1):
            tick, ex, ey, ez, yaw, pitch, x, z, people, rise = read(f, ">I7fIf")
            if tick != frame or not 1 <= people <= 3:
                raise ValueError(f"Invalid ascent pose at {frame}")
            count, = read(f, ">I")
            visible = set(read(f, f">{count}q"))
            mask = f.read(128 * 112)
            patrol = []
            for _ in range(people):
                weapon = f.read(read(f, ">H")[0]).decode()
                palette = np.frombuffer(f.read(69 * 64), dtype=">f4").astype("f4")
                patrol.append((weapon, palette))
            if not {-1, -2} <= visible or len(visible) != count:
                raise ValueError(f"Missing stair or deck at {frame}")
            if rise > 0:
                yield frame, (ex, ey, ez), yaw, pitch, (x, z), rise, visible, patrol, mask
        if f.read(1):
            raise ValueError("Unexpected extra frame")


def rail_band(x, y, z, rgb, level):
    # Intersect the overhead light from the north side with the actual iron
    # rail endpoints. Compare the shadow with adjacent wood on this board only.
    top = 4. + .25 * level
    board = (abs(x - (88.25 - .10 * level)) < .085) & (abs(y - top) < .0015)
    xx = x[board]
    start, end = np.array([88.21, 4.79]), np.array([87., 7.79])
    delta = end - start
    t = (xx - start[0] + .08 * (start[1] - top)) / (delta[0] - .08 * delta[1])
    centre = 97.49 + .29 * (start[1] + t * delta[1] - top)
    error = z[board] - centre
    luma = rgb[board] @ np.array([.2126, .7152, .0722])
    bins = [luma[abs(error - offset) < .018] for offset in (-.077, .0, .077)]
    if min(map(len, bins)) < 8:
        return None
    left, mid, right = (np.median(values) for values in bins)
    core = abs(error) < .06
    weight = np.maximum(0, min(left, right) - luma[core])
    if weight.sum() == 0:
        return 0., 0.
    return min(left, right) - mid, np.average(error[core], weights=weight)


def positions(target, matrix):
    """Recover surface coordinates at covered pixel centres from scene depth."""
    w, h = target.size
    depth = np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)
    ids, = np.nonzero(depth < 1)
    clip = np.array([(ids % w + .5) * (2/w) - 1, (ids // w + .5) * (2/h) - 1,
                     depth[ids] * 2 - 1, np.ones(len(ids))])
    xyz = np.linalg.inv(matrix) @ clip
    return ids, xyz[:3] / xyz[3]


def check(apk, tape, turn=False):
    w, h = (960, 540) if turn else (480, 270)
    ctx, target, ground, maps, _, batches = landscape(apk, w, h, mission=True)
    ground["evening"].value = 1.
    ground["boots"].value = (-500., -500.)
    actors = cloth(ctx)
    with ZipFile(apk) as package:
        meshes = {Path(k).stem: rig_mesh(ctx, actors, package.read(k))
                  for k in package.namelist() if k.startswith("assets/patrol/") and k.endswith(".bin")}
    joints = ctx.texture((4, 69), 4, dtype="f4")
    joints.filter = (gl.NEAREST, gl.NEAREST)
    joints.use(len(maps))
    actors["materialParams_joints"].value = len(maps)
    pieces = {key: vao for _, vao, _, _, key in batches if key in {-1, -2, 230, 231, 232, 233}}

    def rgb():
        return np.frombuffer(target.read(components=3, alignment=1), np.uint8).reshape(-1, 3).astype(int)

    def draw(visible, patrol):
        target.clear(depth=1)
        for key, vao in pieces.items():
            if key in visible:
                vao.render()
        for i, (weapon, palette) in enumerate(patrol):
            joints.write(palette.tobytes())
            meshes["sentry" if i else "soldier"].render()
            meshes[weapon].render()

    treads, signal, shadows, eaves = {}, [], [], []
    bands = {level: [] for level in range(5, 10)}
    for frame, eye, yaw, pitch, boots, rise, visible, patrol, mask in climb(tape, 40 if turn else 135):
        matrix = camera(eye, yaw, pitch, w / h)
        for program in (ground, actors):
            program["eye"].value = eye
            program["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())
        maps["patrolShade"].write(mask)
        ground["deckBoots"].value = boots if rise == 3. else (-500., -500.)
        # Render both the deck and the stair with all nearby occluders. Recover
        # world coordinates at pixel centres after the actors and guns write depth.
        draw(visible, patrol)
        ids, (x, y, z) = positions(target, matrix)
        if turn:
            if abs(yaw - (252 + frame)) > .01 or abs(pitch + 25) > .01 or rise != 1.5:
                raise ValueError(f"Not the stationary rail inspection at {frame}")
            colours = rgb()[ids]
            for level, samples in bands.items():
                band = rail_band(x, y, z, colours, level)
                if band is not None:
                    samples.append(band)
            continue
        if rise < 3.:
            level = min(12, int((rise + 1e-5) * 4) + 1)
            board = (abs(x - (88.25 - .10 * level)) < .093) & (abs(z - 98.05) < .495)
            # The exposed ends of the tread extend past the silhouette.
            pixels = board & (abs(z - boots[1]) > .26) & (abs(y - (3.965 + level * .25)) < .038)
            treads[level] = max(treads.get(level, 0), int(pixels.sum()))
            continue
        basket = (np.hypot(x - 84., z - 95.) < .48) & (y > 7.04) & (y < 7.57)
        signal.append((int(basket.sum()), frame))
        if frame in (90, 105, 120, 135):
            # Remove just the animated mask. Contact shade on the deck stays intact.
            before = rgb()
            # Compare the windblown west edge and the clear standing space on
            # the same roof. Exclude raised seams, the basket and the soldier.
            sheet = (abs(y - 7.) < .002) & (z > 95.7) & (z < 97.65)
            rim = sheet & (x > 81.27) & (x < 81.63)
            walk = sheet & (x > 82.2) & (x < 83.1)
            if min(rim.sum(), walk.sum()) >= 65:
                luma = before[ids] @ np.array([.2126, .7152, .0722])
                ice = np.percentile(luma[rim], 75)
                clear = np.median(luma[walk])
                eaves.append((frame, round(float(ice), 1), round(float(clear), 1)))
            maps["patrolShade"].write(bytes(len(mask)))
            draw(visible, patrol)
            changed = (rgb()[ids] - before[ids]).max(axis=1) > 6
            if np.any(changed & (abs(y - 7.009) > .016)):
                raise ValueError(f"Shadow escaped the deck at {frame}")
            shadows.append((frame, int(changed.sum())))
    if turn:
        stable = []
        for level, samples in bands.items():
            if not samples:
                continue
            contrast, offset = np.array(samples).T
            print("Tread", level, "views", len(samples), "minimum luma drop", round(contrast.min(), 1),
                  "maximum centre error (mm)", round(abs(offset).max()*1000, 1))
            if len(samples) == 40 and contrast.min() >= 10 and abs(offset).max() <= .012:
                stable.append(level)
        if len(stable) != len(bands):
            raise ValueError("Lost the rail shadow during the turn")
        return
    print("Clearest visible pixels per approaching tread", treads)
    print("Roof samples", len(signal), "least basket pixels", min(signal), "last", signal[-1])
    print("Moving shadow pixels on the deck", shadows)
    print("West frost and clear deck luma", eaves)
    if len(eaves) < 3 or any(ice - clear < 25 or ice > 235 for _, ice, clear in eaves):
        raise ValueError("Missing roof frost or buried footpath")
    if set(treads) != set(range(1, 13)) or min(treads.values()) < 12:
        raise ValueError("A tread is obscured throughout its approach")
    if len(signal) < 45 or signal[-1][0] < 300 or min(signal)[0] < 30:
        raise ValueError("Lost sight of the signal")
    if len(shadows) != 4 or any(count < 40 for _, count in shadows):
        raise ValueError("Missing projected silhouette on the roof")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("tape", type=Path)
    parser.add_argument("--turn", action="store_true", help="Check the 40 paused views from RailTurnTest")
    args = parser.parse_args()
    check(args.apk, args.tape, args.turn)
