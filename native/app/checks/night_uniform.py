"""Probe the packaged patrol in an isolated Mesa replay of the climb, without the HUD."""
import argparse
from pathlib import Path
from struct import pack_into, unpack_from
from zipfile import ZipFile

import moderngl as gl
import numpy as np

from night_replay import camera, cloth, read, rig_mesh


def poses(trace):
    # NightRouteRecorder emits the player first and stores column-major joint matrices.
    with trace.open("rb") as tape:
        for frame in range(1, 91):
            tick, ex, ey, ez, yaw, pitch, _, _, actors, rise, count = read(tape, ">I7fIfI")
            if tick != frame or not 1 <= actors <= 3 or not 1 <= count <= 128 or not 0 <= rise <= 3:
                raise ValueError("Expected the ascent.bin stair take")
            tape.seek(8 * count + 128 * 112, 1)
            for actor in range(actors):
                tape.seek(read(tape, ">H")[0], 1)
                pose = np.frombuffer(tape.read(69 * 64), dtype=">f4").reshape(69, 4, 4)
                if actor == 0 and frame >= 60:
                    if (frame < 75) != (rise < 3):
                        raise ValueError("Expected to reach the landing at tick 75")
                    yield frame, np.array([ex, ey, ez]), yaw, pitch, pose.astype("f4")


def leg_samples(mesh):
    # SDA1 positions, colour, joint indices and weights, followed by face indices.
    n, k = unpack_from(">II", mesh, 8)
    vertices = np.frombuffer(mesh, "3f4,4u1,4u1,4u2", count=n, offset=16)
    faces = np.frombuffer(mesh, "<u2", count=k, offset=16 + 28 * n).reshape(-1, 3)
    x, y, z = vertices["f0"][faces].mean(axis=1).T
    # Track the backs of both trouser legs through the knee bends.
    corners = vertices[faces[(z > .055) & (abs(x) < .235) & (y > .34) & (y < .82)]]
    local = np.dstack([corners["f0"], np.ones(corners.shape)])
    weights = corners["f3"] / 65535.

    def track(pose, view, target, live, plain):
        # Independently skin each corner, then project the same triangle centre
        # each tick. Reject points behind another limb or off the silhouette.
        matrices = pose[corners["f2"]]
        world = np.einsum("nti,ntk,ntkij->ntj", local, weights, matrices).mean(axis=1)
        clip = world @ view.T
        u, v, depth = (clip[:, :3] / clip[:, 3:]).T
        w, h = target.size
        col = np.floor((1 + u) * .5 * w).astype(int)
        row = np.floor((1 - v) * .5 * h).astype(int)
        if min(col) < 0 or max(col) >= w or min(row) < 0 or max(row) >= h:
            raise ValueError("Lost a leg during the ascent")
        pixels = target.read(attachment=-1, components=1, dtype="f4")
        front = np.frombuffer(pixels, np.float32).reshape(h, w)[::-1]
        # Allow for rounding to the nearest pixel at grazing angles.
        visible = abs(front[row, col] - (.5 * depth + .5)) < .00007
        dye = (live[row, col, :3] - plain[row, col, :3]) @ [.2126, .7152, .0722]
        return np.where(visible, dye, np.nan), world[:, 1].mean()

    return track


def motion(samples):
    dyes, heights = map(np.asarray, zip(*samples))
    steps = np.abs(np.diff(dyes, axis=0))
    pairs = np.isfinite(steps).sum(axis=1)
    if pairs.min() < 100 or np.ptp(heights) < .5:
        raise ValueError("Not enough visible leg samples or no stair motion")
    peak = np.nanmedian(steps, axis=1).max()
    spread = np.ptp(np.nanpercentile(dyes, [10, 90], axis=1), axis=0).min()
    print(f"{len(samples)} poses | {pairs.sum()} visible pairs | peak median change {peak:.1f}/255 | "
          f"minimum dye p90-p10 {spread:.1f}/255")
    if peak > 5 or spread < 30:
        raise ValueError("Trouser print shifted or disappeared across a joint")


def inspect(apk, trace):
    width, height = 960, 540
    ctx = gl.create_standalone_context(backend="egl")
    target = ctx.simple_framebuffer((width, height))
    target.use()
    ctx.enable(gl.DEPTH_TEST)
    program = cloth(ctx)
    with ZipFile(apk) as package:
        path = "assets/materials/patrol.filamat"
        if package.read(path) != (Path(__file__).resolve().parents[1] / "src/main" / path).read_bytes():
            raise ValueError("Check out the patrol revision used to build the APK")
        equipped = package.read("assets/patrol/soldier.bin")
        armed = package.read("assets/patrol/sentry.bin")

    def underlayer(data, cloth, gear):
        # Compare the same jacket mesh. Both teams now have extra raised kit.
        n, k = unpack_from(">II", data, 8)
        roles = data[16 + 15:16 + n * 28:28]
        assert set(roles) == {cloth, gear} and list(roles) == sorted(roles, reverse=True)
        plain_n = roles.count(cloth)
        indices = np.frombuffer(data, "<u2", count=k, offset=16 + 28 * n)
        plain_k = np.count_nonzero(indices < plain_n)
        assert plain_k % 3 == 0 and (indices[:plain_k] < plain_n).all()
        body = bytearray(data[:16 + 28 * plain_n])
        body.extend(data[16 + n * 28:16 + n * 28 + 2 * plain_k])
        pack_into(">II", body, 8, plain_n, plain_k)
        return body, plain_n

    base_foe, _ = underlayer(armed, 255, 176)
    sentry = rig_mesh(ctx, program, base_foe)
    carrier = rig_mesh(ctx, program, armed)
    body, plain_n = underlayer(equipped, 240, 208)
    soldier = rig_mesh(ctx, program, body)
    dressed = rig_mesh(ctx, program, equipped)
    track = leg_samples(body)
    # Host-only control. Retag the exact same uniform geometry as an unused role that skips cloth and gun finish.
    body[16 + 15:16 + 28 * plain_n:28] = bytes([160]) * plain_n
    unprinted = rig_mesh(ctx, program, body)
    joints = ctx.texture((4, 69), 4, dtype="f4")
    joints.filter = (gl.NEAREST, gl.NEAREST)
    joints.use(0)
    program["materialParams_joints"].value = 0

    def render(model, eye, pose, shift=0):
        matrix = camera(eye, yaw, pitch, width / height)
        matrix[0] += matrix[3] * (2 * shift / width)
        program["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())
        program["eye"].value = tuple(eye)
        joints.write(pose.tobytes())
        target.clear(0, 0, 0, 0, depth=1)
        model.render()
        rgba = target.read(components=4, alignment=1)
        return np.frombuffer(rgba, np.uint8).reshape(height, width, 4)[::-1].astype(np.float32)

    samples = []
    for tick, eye, yaw, pitch, pose in poses(trace):
        ally = render(soldier, eye, pose)
        plain = render(unprinted, eye, pose)
        view = camera(eye, yaw, pitch, width / height)
        samples.append(track(pose, view, target, ally, plain))
        if tick not in (60, 75, 90):
            continue
        foe = render(sentry, eye, pose)
        visible = ally[:, :, 3] > 0
        if not np.array_equal(visible, foe[:, :, 3] > 0):
            raise ValueError("Uniforms no longer share one silhouette")
        with_vest = render(carrier, eye, pose)
        if np.any(visible & (with_vest[:, :, 3] == 0)) or np.array_equal(foe, with_vest):
            raise ValueError("Sentry carrier disappeared or cut the base silhouette")
        with_webbing = render(dressed, eye, pose)
        if np.any(visible & (with_webbing[:, :, 3] == 0)) or np.array_equal(ally, with_webbing):
            raise ValueError("Raised webbing disappeared or cut the base silhouette")
        rows, cols = np.nonzero(visible)
        span = np.ptp(rows) + 1
        if not 245 <= span <= 290:
            raise ValueError("Expected the full climbing figure in chase view")

        # Preserve the exact view and pose. Shift both eye and actor in metres,
        # then move the image by 13 pixels. World and screen prints both swim.
        offset = np.array([2.51, .73, -1.19])
        moved = pose.copy()
        moved[:, 3, :3] += offset
        translated = render(soldier, eye + offset, moved, 13)
        delta = np.abs(ally[rows, cols, :3] - translated[rows, cols + 13, :3])
        drift = np.percentile(delta.max(axis=1), 95)
        y, x = np.indices(visible.shape)
        level = (y - rows.min()) / span
        luma = with_webbing[:, :, :3] @ [.2126, .7152, .0722]

        # Trim away the silhouette and weapon arm before sampling the back.
        back = visible & (level > .18) & (level < .37)
        back &= np.abs(x - np.median(x[back])) < .07 * span
        shell = visible & (level > .015) & (level < .10)
        leg = visible & (level > .55) & (level < .77)
        if min(back.sum(), shell.sum(), leg.sum()) < 500:
            raise ValueError("Insufficient uniform samples")
        contrasts = [np.ptp(np.percentile(luma[zone], [10, 90])) for zone in (shell, back, leg)]
        edges = np.abs(np.diff(luma, axis=1))[back[:, 1:] & back[:, :-1]]
        detail = np.percentile(edges, 75)
        green = (with_webbing[back, 1] - with_webbing[back, 0]).mean()
        earth = (foe[back, 0] - foe[back, 1]).mean()
        print(f"{tick} | helmet/back/leg p90-p10 {np.round(contrasts, 1)} | "
              f"back step p75 {detail:.1f} | green/red leads {green:.1f}/{earth:.1f} | "
              f"translated p95 change {drift:.1f}/255")
        if min(contrasts) < 30 or not 5 <= detail <= 26 or min(green, earth) < 7 or drift > 2:
            raise ValueError("Check uniform contrast, detail, team colours or print stability")

        # Back up along the sightline until the full figure is approximately
        # 28 px tall. The cloth must have faded back to the baked vertex colours.
        distant = eye - 36 * view[3, :3]
        small = render(soldier, distant, pose)
        control = render(unprinted, distant, pose)
        far_height = np.ptp(np.nonzero(small[:, :, 3])[0]) + 1
        if not 24 <= far_height <= 32 or np.abs(small - control).max() > 2:
            raise ValueError("Unresolved print remains on the distant silhouette")
        if not np.array_equal(ally, render(soldier, eye, pose)):
            raise ValueError(f"Repeated draw of tick {tick} changed the patrol")
    motion(samples)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("trace", type=Path)
    args = parser.parse_args()
    inspect(args.apk, args.trace)
