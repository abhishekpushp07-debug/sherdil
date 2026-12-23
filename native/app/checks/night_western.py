"""Compare the visible moving patrols against the western notch during the glance."""
import numpy as np

from night_assets import read


class WesternLine:
    def __init__(self):
        self.fov = 46.
        self.first = {}
        self.sightings = {}
        self.together = []

    def roster(self, tape, frame):
        fov, count = read(tape, ">fI")
        if (not 32. <= fov <= 46. or abs(self.fov - fov) > .8 or count > 10
                or (frame <= 61 and fov != 46.) or (121 <= frame <= 169 and fov > 33.)):
            raise ValueError(f"Unexpected zoom or roster size at {frame}")
        self.fov = fov
        ids = read(tape, f">{count}q")
        if len(set(ids)) != count or not set(ids) <= {*range(101, 107), *range(112, 116)}:
            raise ValueError(f"Unexpected west roster at {frame}")
        self.ids = ids
        self.backdrop = None

    def before_actor(self, target, i):
        if i and self.ids[i - 1] >= 112 and self.backdrop is None:
            self.backdrop = target.read(components=3, alignment=1)

    def inspect(self, target, equipment, joints, poses, pixels, frame):
        if self.backdrop is None:
            return

        def depth():
            return np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)

        # Include rocks, fence, the soldier and other men in the reference depth.
        # Only count a body sample if it survived the complete frame.
        finished = depth()
        centres = []
        for guard, pose in zip(self.ids, poses[1:]):
            if guard < 112:
                continue
            target.clear(depth=1)
            joints.write(pose)
            equipment["sentry"].render()
            body = depth()
            mask = (body < 1.) & (body == finished)
            count = int(mask.sum())
            if count < 5:
                continue

            def luma(raw):
                return np.frombuffer(raw, np.uint8).reshape(-1, 3)[mask] @ [.2126, .7152, .0722]
            contrast = np.median(abs(luma(pixels) - luma(self.backdrop)))
            if contrast < 8:
                continue
            centres.append(float(np.mean(np.flatnonzero(mask) % target.width)))
            self.first.setdefault(guard, frame)
            self.sightings.setdefault(guard, []).append(count)
        if len(centres) >= 3 and min(np.diff(sorted(centres))) >= 5.:
            self.together.append(frame)

    def verify(self):
        print(f"First separate body samples {self.first}, three clear at {self.together}")
        for guard, counts in self.sightings.items():
            print(f"West {guard} visible on {len(counts)} frames, peak {max(counts)} body pixels")
        if len(self.together) < 5 or len(self.first) < 3 or min(self.first.values()) > 121:
            raise ValueError("The western group did not emerge clearly during the glance")
        if min(max(values) for values in self.sightings.values()) < 46:
            raise ValueError("The western patrol is too small to read in the reveal")
