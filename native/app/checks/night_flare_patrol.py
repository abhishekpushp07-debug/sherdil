"""Move the same recorded frame under the flare and into shelter, isolating the uniforms."""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZipFile

import moderngl as gl
import numpy as np
from PIL import Image

from night_rail_contact import joints, route
from night_replay import camera, cloth, draw_kit, rig_mesh


def check(apk, trace, output):
    ctx = gl.create_standalone_context(backend="egl")
    target = ctx.simple_framebuffer((320, 400))
    target.use()
    ctx.enable(gl.DEPTH_TEST)
    shader = cloth(ctx)
    if "flare" not in shader:
        raise ValueError("Soldier still ignores the light on the ground")
    with ZipFile(apk) as package:
        path = "assets/materials/patrol.filamat"
        if package.read(path) != (Path(__file__).resolve().parents[1] / "src/main" / path).read_bytes():
            raise ValueError("Mismatched soldier material")
        models = {key: rig_mesh(ctx, shader, package.read(f"assets/patrol/{key}.bin"))
                  for key in ("soldier", "sentry", "insas", "ruck1")}

    _, (px, pz, rise), pose = list(route(trace))[314]
    bones = ctx.texture((4, 69), 4, dtype="f4")
    bones.filter = (gl.NEAREST, gl.NEAREST)
    bones.use(0)
    shader["materialParams_joints"].value = 0

    def sample(x, z, high, sentry):
        placed = joints(pose)
        # Translate the entire skeleton and rifle together. This is an inspection
        # fixture, independent of pathfinding and the mission's actual firing time.
        placed[:, :3, 3] += [x - px, high - rise, z - pz]
        bones.write(placed.transpose(0, 2, 1).astype("f4").tobytes())
        eye = (x + 1.88, 5.24 + high, z + 1.22)
        matrix = camera(eye, -57., -8., .8)
        shader["eye"].value = eye
        shader["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())

        def render(level):
            target.clear(.18, .22, .27, 1., depth=1)
            shader["flare"].value = (35., 108., 1 / 55, level)
            draw_kit(models, "insas" if sentry else "insas+1", sentry)
            rgb = np.frombuffer(target.read(components=3), np.uint8).reshape(400, 320, 3)
            dep = np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)
            return rgb[::-1], dep.reshape(400, 320)[::-1]

        before, depth = render(0.)
        lit, after = render(1.)
        faded, _ = render(.5)
        end, _ = render(0.)
        mask = depth < 1.
        if (mask.sum() < 8000 or mask[:5].any() or mask[-5:].any() or
                not np.array_equal(depth, after) or not np.array_equal(end, before)):
            raise ValueError("Missing body, moving geometry or residual flare")
        diff = lit.astype(float) - before
        if np.abs(faded.astype(float) - before - .5 * diff).max() > 1.01:
            raise ValueError("Flicker at half-strength")
        return float(diff[mask].mean()), before, lit

    views = []
    for sentry in (False, True):
        centre, dark, lit = sample(35., 108., 0., sentry)
        approach, _, _ = sample(5.7, 118., 0., sentry)
        lee, _, _ = sample(4.1, 113., 0., sentry)
        gate, _, _ = sample(4.1, 118.4, 0., sentry)
        print(f"Behind stone +{lee:.2f}, open saddle +{gate:.2f}")
        if lee > .1 or gate < 5:
            raise ValueError("Flare leaking through the west wall or missing the open notch")
        far, _, _ = sample(95., 108., 0., sentry)
        sheltered, _, _ = sample(54., 96., 0., sentry)
        inside, _, _ = sample(84., 96., 0., sentry)
        roof, _, _ = sample(84., 96., 3., sentry)
        print("guard" if sentry else "player", np.round([centre, approach, far, sheltered, inside, roof], 2))
        if not (6 < approach < centre < 50 and roof > 0 and far == sheltered == inside == 0):
            raise ValueError("Incorrect patrol lighting or room leakage")
        views.extend((dark, lit))
    Image.fromarray(np.concatenate(views, axis=1)).save(output)
    ctx.release()


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("trace", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    check(args.apk, args.trace, args.output)
