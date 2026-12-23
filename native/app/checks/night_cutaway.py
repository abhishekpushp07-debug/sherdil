"""Measure discontinuities in the encoded 30 Hz BunkerEntryTest movie on the host."""
import argparse
from fractions import Fraction
import json
from pathlib import Path
import subprocess

import numpy as np


# One second of context on each side of the two threshold crossings (274 and 382).
# Indices denote the destination frame of an adjacent pair, starting with 1 -> 2.
WINDOWS = (("entry", 244, 303), ("room", 304, 351), ("exit", 352, 411))
FRAMES = 420


def decode(path):
    probe = subprocess.check_output([
        "ffprobe", "-v", "error", "-select_streams", "v:0", "-show_entries",
        "stream=width,height,avg_frame_rate", "-of", "json", str(path),
    ])
    stream, = json.loads(probe)["streams"]
    if (stream["width"], stream["height"]) != (960, 540) or Fraction(stream["avg_frame_rate"]) != 30:
        raise ValueError(f"{path} must be the original 960x540, 30 Hz bunker replay")
    # Passthrough avoids interpolating or duplicating a missing frame. Read one extra
    # frame at most, so a longer or truncated recording cannot silently change the route.
    raw = subprocess.check_output([
        "ffmpeg", "-v", "error", "-xerror", "-nostdin", "-threads", "1", "-filter_threads", "1",
        "-i", str(path), "-map", "0:v:0", "-frames:v", str(FRAMES + 1), "-fps_mode", "passthrough",
        "-vf", "scale=240:135:flags=area", "-pix_fmt", "gray", "-f", "rawvideo", "-",
    ])
    if len(raw) != FRAMES * 240 * 135:
        raise ValueError(f"Expected {FRAMES} decoded frames, got {len(raw) / (240 * 135):g}")
    # A tile averages 12x12 source pixels. Fine texture motion and codec noise tend
    # to cancel, while an abruptly appearing near wall changes many adjacent tiles.
    return np.frombuffer(raw, np.uint8).reshape(FRAMES, 45, 3, 80, 3).mean(axis=(2, 4))


def largest(mask):
    """Percentage covered by the largest edge-connected component, no diagonal bridges."""
    stride = mask.shape[1] + 2
    remaining = set(np.flatnonzero(np.pad(mask, 1)).tolist())
    peak = 0
    while remaining:
        group = [remaining.pop()]
        for at in group:
            for other in (at - 1, at + 1, at - stride, at + stride):
                if other in remaining:
                    remaining.remove(other)
                    group.append(other)
        peak = max(peak, len(group))
    return 100 * peak / mask.size


def measure(tiles):
    # A frozen picture, featureless fade or missing room segment is not a smoother cutaway.
    contrast = tiles.std(axis=(1, 2))
    if contrast.min() < 8:
        raise ValueError(f"Blank or flat frame {contrast.argmin() + 1}")
    change = np.diff(tiles, axis=0)
    motion = np.abs(change).mean(axis=(1, 2))
    if np.any(np.convolve(motion < .2, np.ones(3), mode="valid") == 3):
        raise ValueError("Frozen sequence of four frames")
    for name, start, end in WINDOWS:
        if np.median(motion[start-2:end-1]) < 1:
            raise ValueError(f"No sustained movement during {name}")
    # Separate brightening from darkening. A large wall can pop on one side and
    # leave the opposite side unchanged, producing little whole-frame exposure change.
    jumps = np.abs(change.mean(axis=(1, 2)))
    area = np.array([max(largest(d >= 32), largest(d <= -32)) for d in change])
    return jumps, area, motion


def inspect(path):
    jumps, area, motion = measure(decode(path))
    print(f"{path.name} | {len(jumps)} adjacent pairs | 12x12 blocks | same-sign change >= 32/255")
    for name, start, end in (("all", 2, FRAMES), *WINDOWS):
        window = slice(start - 2, end - 1)
        i = int(jumps[window].argmax()) + window.start
        j = int(area[window].argmax()) + window.start
        print(f"{name:5} peak mean luma step {jumps[i]:5.2f}/255 ({i+1}->{i+2}), "
              f"peak coherent area {area[j]:5.2f}% ({j+1}->{j+2}), "
              f"median absolute block change {np.median(motion[window]):.2f}/255")
    return jumps, area, motion


def check(movie, baseline=None):
    reference = inspect(baseline) if baseline else None
    jumps, area, motion = inspect(movie)
    failures = []
    if reference is not None:
        room = slice(WINDOWS[0][1] - 2, WINDOWS[-1][2] - 1)
        # Report the original event pairs even if the new peak shifts to another tick.
        for name, start, end in WINDOWS:
            observed = slice(start - 2, end - 1)
            peaks = {int(values[observed].argmax()) + observed.start for values in reference[:2]}
            for i in sorted(peaks):
                print(f"{name} reference pair {i+1}->{i+2} | mean step {reference[0][i]:.2f} -> "
                      f"{jumps[i]:.2f}/255 | coherent area {reference[1][i]:.2f} -> {area[i]:.2f}%")
        for label, before, after in zip(("mean step", "coherent area"), reference[:2], (jumps, area)):
            old, new = before[room].max(), after[room].max()
            print(f"Shelter peak {label} {old:.2f} -> {new:.2f}")
            if new > old * 1.25 + 1:
                failures.append(f"larger shelter {label}")
        if np.median(motion[room]) < .5 * np.median(reference[2][room]):
            failures.append("shelter motion fell below half the reference")
    # Independent engineering bounds, applied throughout the movie. A single step
    # must not change mean brightness by 1/32 of scale or replace 1/16 of the image
    # with a contiguous region at least 1/8 of scale lighter or darker.
    for index in np.flatnonzero((jumps >= 8) | (area >= 6.25))[:8]:
        failures.append(f"{index+1}->{index+2} mean {jumps[index]:.2f}/255 area {area[index]:.2f}%")
    if failures:
        raise ValueError("Check cutaway transitions: " + ", ".join(failures))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("movie", type=Path)
    parser.add_argument("--baseline", type=Path)
    args = parser.parse_args()
    check(args.movie, args.baseline)
