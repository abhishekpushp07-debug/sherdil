"""Draw a host-only animation proof from the Android unit test's camera and bone trace."""
from argparse import ArgumentParser
from contextlib import nullcontext
from io import BytesIO
from pathlib import Path
import subprocess
from zipfile import ZipFile

import moderngl as gl
import numpy as np
from PIL import Image

from chowki_orbit import camera, material, upload
from night_assets import equipment_name, read


def draw_kit(models, record, sentry=False):
    gun, level = equipment_name(record)
    if sentry and level:
        raise ValueError("Unexpected field pack on a sentry")
    models["sentry" if sentry else "soldier"].render()
    for step in range(1, level + 1):
        models[f"ruck{step}"].render()
    models[gun].render()
    return level


def cloth(ctx):
    # Keep the deformation and lighting expressions from the app. The host uses absolute
    # coordinates where the Android engine applies its camera-relative model transform.
    src = (Path(__file__).resolve().parents[1] / "materials/patrol.mat").read_text()
    vertex, fragment = src.split("vertex {", 1)[1].split("fragment {")
    vertex = vertex.strip()[:-1].replace("highp ", "").replace(
        "void materialVertex(inout MaterialVertexInputs material)", "void main()")
    vertex = vertex.replace("getPosition()", "point").replace("getCustom0()", "joints")
    vertex = vertex.replace("getCustom1()", "vec4(weights) / 65535.0")
    vertex = vertex.replace("material.bindPoint", "variable_bindPoint")
    vertex = vertex.replace("material.color", "color").replace("materialParams.magazineDelta", "magazineDelta")
    vertex = vertex.replace("materialParams.mechanism", "mechanism")
    vertex = vertex.replace("material.worldPosition = getWorldFromModelMatrix() * vec4(p, 1.0);",
                            "tint = color; atWorld = p; gl_Position = m * vec4(p, 1.0);")
    fragment = fragment.strip()[:-1].replace("highp ", "").replace(
        "void material(inout MaterialInputs material)", "void main()")
    fragment = fragment.replace("prepareMaterial(material);", "").replace("getWorldPosition()", "atWorld")
    fragment = fragment.replace("getUserWorldPosition()", "atWorld").replace("materialParams.flare", "flare")
    fragment = fragment.replace("materialParams.dressing", "dressing")
    fragment = fragment.replace("getWorldCameraPosition()", "eye").replace("getColor()", "tint")
    fragment = fragment.replace("material.baseColor", "pixel")
    return ctx.program(vertex_shader="""#version 330
        in vec3 point;
        in vec4 color, joints;
        in uvec4 weights;
        uniform mat4 m;
        uniform mat4 magazineDelta;
        uniform vec4 mechanism;
        uniform sampler2D materialParams_joints;
        out vec3 atWorld;
        out vec4 variable_bindPoint;
        out vec4 tint;
    """ + vertex, fragment_shader="""#version 330
        in vec3 atWorld;
        in vec4 variable_bindPoint;
        in vec4 tint;
        uniform vec3 eye;
        uniform vec4 flare;
        uniform vec4 dressing;
        out vec4 pixel;
    """ + fragment)


def rig_mesh(ctx, actors, data):
    mesh = BytesIO(data)
    header, count, n, k = read(mesh, ">4sIII")
    assert header == b"SDA1" and count == 69
    vertices = ctx.buffer(mesh.read(n * 28))
    indices = ctx.buffer(mesh.read(k * 2))
    if mesh.read(1):
        raise ValueError("Trailing actor data")
    return ctx.vertex_array(actors,
        [(vertices, "3f 4f1 4f1 4u2", "point", "color", "joints", "weights")],
        indices, index_element_size=2)


def inspect_trench(target, deferred, width, height, subject):
    """Measure each building after terrain, the parapet and the patrol have written depth."""
    def capture():
        return np.frombuffer(target.read(components=3, alignment=1), np.uint8).reshape(height, width, 3)

    before = capture()
    silhouettes = []
    for name, keys in (("armoury", {-3, 234, 235, 236, 237, 238, 240}),
                       ("signal", {-2, 230, 231, 232, 233})):
        for key, vao in deferred:
            if key in keys:
                vao.render()
        after = capture()
        rows, cols = np.nonzero(np.any(after != before, axis=2))
        if len(rows) < 1200:
            raise ValueError(f"{name} has only {len(rows)} visible pixels")
        margin = min(rows.min(), height-1-rows.max(), cols.min(), width-1-cols.max())
        grey = after[rows, cols] @ np.array([.2126, .7152, .0722])
        low, high = np.percentile(grey, [10, 90])
        print(f"{width} {name} area={len(rows)}px margin={margin}px luma10-90={low:.1f}..{high:.1f}")
        if subject in (None, name) and (margin < 6 or high - low < 18):
            raise ValueError(f"{name} clipped or low contrast")
        silhouettes.append((cols.min(), cols.max()))
        before = after
    gap = silhouettes[1][0] - silhouettes[0][1]
    if gap < 12:
        raise ValueError("Building footprints overlap or are too close")
    print(f"Clear lateral separation {gap}px")


IDENTITY = np.eye(4, dtype="f4").tobytes()


def door_transform(tape):
    # Filament and desktop GL both take a column-major, single precision matrix.
    return np.array(read(tape, ">16f"), dtype="f4").reshape(4, 4).T


def render_leaf(program, vao, model):
    program["model"].write(model.T.tobytes())
    vao.render()
    program["model"].write(IDENTITY)


def bank_depth(target, bank, poses, joints, meshes, frame):
    """Compare isolated posed geometry with the depth actually sent to the movie."""
    def depth():
        return np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)

    scene = depth()
    target.clear(depth=1)
    bank.render()
    snow = depth()
    if (snow < 1).sum() < 100:
        raise ValueError(f"Missing snowbank at {frame}")
    target.clear(depth=1)
    joints.write(poses[0])
    meshes["soldier"].render()
    body = depth()
    if (body < 1).sum() < 150:
        raise ValueError(f"Lost the shoulder view at {frame}")
    # Discount sub-centimetre differences where the boots meet the terrain.
    hidden = float(np.mean((body - scene)[body < 1] > .00015))
    target.clear(depth=1)
    for pose in poses[1:]:
        joints.write(pose)
        meshes["sentry"].render()
    guards = depth()
    behind = (guards < 1) & (guards > snow + .00001)
    if np.any(scene[behind] > snow[behind] + .000001):
        raise ValueError(f"A guard appeared through the snow at {frame}")
    return hidden, int(behind.sum()), int(((guards < 1) & (scene == guards)).sum())


def yard_visibility(target, poses, joints, equipment, tick):
    """Count each body against the finished image, including weapons and other actors."""
    def depth():
        return np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)

    finished = depth()
    pair = 915 <= tick <= 945
    if len(poses) < (3 if pair else 2):
        raise ValueError(f"Missing yard patrol at tick {tick}")
    counts = []
    for index, pose in enumerate(poses[:3 if pair else 2]):
        target.clear(depth=1)
        joints.write(pose)
        equipment["sentry" if index else "soldier"].render()
        body = depth()
        pixels = int(((body < 1.) & (body == finished)).sum())
        if pixels < (80 if index else 350):
            raise ValueError(f"Yard actor {index} only has {pixels} visible pixels at tick {tick}")
        counts.append(pixels)
    return counts


def weapon_uniform_frames(path, limit):
    # Optional recorder sidecar: 16 column-major matrix values and 4 action values per frame.
    raw = path.read_bytes()
    stride = 20 * 4
    if len(raw) % stride or len(raw) < limit * stride:
        raise ValueError("Weapon uniform sidecar must contain 80 bytes per frame")
    frames = np.frombuffer(raw, dtype=">f4").reshape(-1, 20)
    if not np.isfinite(frames).all():
        raise ValueError("Weapon uniform sidecar contains a non-finite value")
    return frames[:limit].astype("f4")


def dressing_frames(path, limit):
    # Player-only, one independent record per trace frame. Permit prefix replays.
    raw = path.read_bytes()
    if len(raw) % 8 or len(raw) < limit * 8:
        raise ValueError("Dressing sidecar must contain 8 bytes per frame")
    frames = np.frombuffer(raw, dtype=">f4").reshape(-1, 2)
    if not np.isfinite(frames).all() or (frames < 0).any() or (frames > 1).any():
        raise ValueError("Dressing opacity and length must be finite and in [0, 1]")
    return frames[:limit].astype("f4")


def set_weapon_uniforms(actors, frame):
    actors["magazineDelta"].write(frame[:16].tobytes())
    actors["mechanism"].value = tuple(frame[16:])


def replay(apk, trace, output, limit, vista=None, bunker=False, trench=None, ascent=False, armoury=False,
           bank=False, rail=False, sights=False, tank_return=False, low_trail=False, yard_pass=False,
           distant=False, engagement=False, roll=False, flare=False, western=False, inspect_landing=False,
           weapon_uniforms=None, dressing=None):
    if inspect_landing and (not engagement or trace.name != "landing.bin"):
        raise ValueError("Use --engagement and GuardLandingTest's landing.bin for the inspection lens")
    if western:
        from night_western import WesternLine
        line = WesternLine()
        flare = True
    ascent = ascent or tank_return
    route = (bunker or ascent or armoury or bank or rail or sights or low_trail or yard_pass or
             distant or engagement or roll or flare)
    if flare:
        if trace.name != ("western-line.bin" if western else "flare.bin"):
            raise ValueError("Expected FlareFlightTest's ignition from the western trench")
        limit = 210
    if roll:
        if trace.name != "roll-approach.bin":
            raise ValueError("Expected RollApproachTest's hillside run")
        limit = 150
        tumble = []
        obscured = []
    if engagement:
        if trace.name not in ("engagement.bin", "landing.bin"):
            raise ValueError("Expected the cover exchange or guard landing")
        limit = 210
        from zlib import crc32
        stamp = trace.with_name(trace.stem + "-marks.bin").read_bytes()
        if len(stamp) != 32 * limit + 4 or int.from_bytes(stamp[-4:], "big") != crc32(trace.read_bytes()):
            raise ValueError("Ground contacts do not match this patrol trace")
        marks = np.frombuffer(stamp[:-4], dtype=">f4").reshape(limit, 2, 4)
        if not np.isfinite(marks).all() or np.any(marks[:, :, 3] < 0):
            raise ValueError("Invalid guard landing coordinates")
        if trace.stem == "landing":
            # The gun hits on frame 124. The wound itself reaches the yard later.
            age = np.arange(limit) - 123
            first = np.flatnonzero(marks[:, 0, 3])
            if len(first) == 0 or not 20 <= age[first[0]] <= 32:
                raise ValueError("Guard mark must wait for the falling arm")
            start = age[first[0]]
            clock = np.where(age < start, 0, np.where(age < 60, age - start + 17, age + 1))
            if (not np.array_equal(marks[:, 0, 3], clock) or np.any(marks[:, 1])
                    or np.any(marks[:first[0]]) or np.any(marks[first[0]:, 0, :3] != marks[first[0], 0, :3])):
                raise ValueError("Guard contact must stay fixed on the snow through the hold")
    if yard_pass:
        if trace.name != "yard-pass.bin":
            raise ValueError("Expected YardPassTest's live patrol trace")
        limit = 360
        patrol_pixels = []
    if low_trail:
        if trace.name != "low-trail.bin":
            raise ValueError("Expected the live climb from LowTrailTest")
        limit = 330
        crawl_pixels = []
        obscured = []
    width, height = (vista or trench, 720) if (vista or trench) else (640, 360) if bank else (960, 540)
    if distant:
        if trace.name != "distant-look.bin":
            raise ValueError("Expected DistantLookTest's live camera trace")
        width, height, limit = 1280, 720, 105
        distant_heights = []
        distant_contrast = []
        previous_fov = 46.
    if sights:
        if trace.name != "sights.bin":
            raise ValueError("Use the three landmark views from BunkerEntryTest")
        limit = 3
        output.mkdir(parents=True, exist_ok=True)
    if bank:
        if trace.name != "bank.bin":
            raise ValueError("Expected the full crouched walk from ArmouryPassageTest")
        limit = 506
    if armoury:
        if trace.name != "armoury.bin":
            raise ValueError("Expected the snowbank take from ArmouryPassageTest")
        with trace.open("rb") as source:
            if source.read(4) != b"SDH1":
                raise ValueError("Regenerate the armoury take with the moving door")
        limit = 360
    if rail:
        if trace.name != "rail.bin":
            raise ValueError("Expected the paused climb from RailTurnTest")
        limit = 40
    if tank_return:
        if trace.name != "tank-return.bin":
            raise ValueError("Expected the loaded return from TankReturnTest")
        limit = 345
        # Separate from the stable skeletal trace so the original route,
        # muzzle position and every foot contact remain comparable.
        sounds = np.fromfile(trace.with_name("tank-return-sound.bin"), dtype=">f4").reshape(limit, 4)
        if (not np.isfinite(sounds).all() or (sounds[:, 2:] < 0).any() or
                (sounds[:, 3] > 1).any() or (sounds[:, 3] == 1).sum() < 5):
            raise ValueError("Missing or invalid movement sounds")
        obscured = []
        visible_pack = []
    elif ascent:
        if trace.name != "ascent.bin":
            raise ValueError("Expected the stair take from BunkerEntryTest")
        limit = 135
    if trench:
        if trace.name not in {f"trench-{cover}-{width}.bin" for cover in (200, 202)}:
            raise ValueError("Use the matching width from BunkerEntryTest")
        # Two separate looks in the narrower west view. Each must contain
        # its complete subject. Every other view must contain both buildings.
        limit = 2 if trace.name == "trench-200-864.bin" else 1
    if vista:
        # NightVistaTest records four independent views of one instant.
        if trace.name != f"vista-{width}.bin":
            raise ValueError("Use the matching width from NightVistaTest")
        limit = 4
        output.mkdir(parents=True, exist_ok=True)
    guards = None
    if distant or engagement or flare:
        from night_guards import guard_tiles, bind_guard_atlas
        guards = guard_tiles(trace, limit)
    ctx = gl.create_standalone_context(backend="egl")
    target = ctx.simple_framebuffer((width, height))
    target.use()
    ctx.enable(gl.DEPTH_TEST)
    ground = material(ctx)
    actors = cloth(ctx)
    wraps = None if dressing is None else dressing_frames(dressing, limit)
    weapon_frames = None if weapon_uniforms is None else weapon_uniform_frames(weapon_uniforms, limit)
    rest_weapon = np.zeros(20, dtype="f4") if weapon_frames is not None else None
    if engagement or flare:
        from night_shots import ShotLayer
        fire = ShotLayer(ctx)
    batches, equipment = [], {}
    with ZipFile(apk) as package:
        materials = ("valley", "patrol", "shot") if engagement or flare else ("valley", "patrol")
        for name in materials:
            path = "assets/materials/" + name + ".filamat"
            if package.read(path) != (Path(__file__).resolve().parents[1] / "src/main" / path).read_bytes():
                raise RuntimeError("Check out the revision used to build the APK")
        stream = BytesIO(package.read("assets/landscape/pehli.bin"))
        if stream.read(4) != b"SDN1":
            raise RuntimeError("Unexpected scene")
        stream.read(8991 * 4)
        textures = upload(ctx, ground, package, stream, mission=True)
        if guards is not None:
            bind_guard_atlas(ctx, ground, textures)
        ground["evening"].value = 1.0
        for _ in range(read(stream, ">I")[0]):
            key, *bounds = read(stream, ">q6f")
            n, k = read(stream, "<II")
            vertices = ctx.buffer(stream.read(n * 20))
            indices = ctx.buffer(stream.read(k * 2))
            vao = ctx.vertex_array(ground, [(vertices, "3f 4f1 2u2", "point", "color", "texCoord")],
                                   indices, index_element_size=2)
            batches.append((np.array(bounds), vao, key))
        for name in package.namelist():
            if not name.startswith("assets/patrol/") or not name.endswith(".bin"):
                continue
            equipment[Path(name).stem] = rig_mesh(ctx, actors, package.read(name))
    joints = ctx.texture((4, 69), 4, dtype="f4")
    joints.filter = (gl.NEAREST, gl.NEAREST)
    joints.use(len(textures))
    actors["materialParams_joints"].value = len(textures)
    writer = nullcontext(None) if vista or trench or sights else subprocess.Popen([
        "ffmpeg", "-v", "error", "-nostdin", "-f", "rawvideo", "-pix_fmt", "rgb24",
        "-s", f"{width}x{height}", "-r", "30", "-i", "-", "-vf", "vflip", "-c:v", "libx264",
        "-threads", "2", "-crf", "16", "-preset", "fast", "-pix_fmt", "yuv420p", "-movflags",
        "+faststart", "-n", str(output)
    ], stdin=subprocess.PIPE)
    last_y = None
    last_rise = 0.0
    risers = 0
    peak_step, peak_frame = 0.0, 0
    if bank:
        snow, = (vao for _, vao, key in batches if key == 203)
        probes = []
    with BytesIO(trace.read_bytes()) as tape, writer as encoder:
        if armoury:
            tape.read(4)
        for frame in range(1, limit + 1):
            if flare:
                pool = read(tape, ">4f")
                expected = (35., 108., 1 / 55, 1.) if frame > 30 else (0.,) * 4
                if not np.allclose(pool, expected, rtol=0., atol=1e-7):
                    raise ValueError(f"Unexpected flare pool at frame {frame}")
                for program in (actors, ground):
                    program["flare"].value = pool
            if western:
                line.roster(tape, frame)
                fov = line.fov
            if distant:
                fov, = read(tape, ">f")
                if not 19 <= fov <= previous_fov or (frame <= 65 and fov != 46):
                    raise ValueError(f"Unexpected projection at {frame}")
                previous_fov = fov
            tick, ex, ey, ez, yaw, pitch, x, z, people = read(tape, ">I7fI")
            if tick != frame + (757 if yard_pass else 0) or not 1 <= people <= (11 if western else 7 if engagement else 3):
                raise ValueError(f"Invalid tick or actor count at frame {frame}")
            if western and people != len(line.ids) + 1:
                raise ValueError(f"Unmatched patrol poses at {frame}")
            rise = read(tape, ">f")[0] if ascent or rail or sights else 0.0
            if sights:
                focus = 201 if frame == 1 else 208
                if rise != (3. if frame == 3 else 0.):
                    raise ValueError("Expected the final landmark view on the roof")
            if rail and (rise != 1.5 or abs(yaw - 252 - frame) > .01 or abs(pitch + 25) > .01):
                raise ValueError(f"Unexpected rail view at frame {frame}")
            door = door_transform(tape) if armoury else None
            if ascent:
                if not last_rise <= rise <= min(3., last_rise + .09001):
                    raise ValueError(f"Unexpected stair jump at frame {frame}")
                if 0.0 < rise < 3.0:
                    risers += 1
                if rise == 3.0 and last_rise < rise:
                    print(f"Reached the signal roof at frame {frame} after {risers} intermediate samples")
                last_rise = rise
            if route or trench:
                # NightRouteRecorder captures the live cutaways and items after each game tick.
                count, = read(tape, ">I")
                if not 1 <= count <= 128:
                    raise ValueError("Invalid visible batch count")
                shown = set(read(tape, f">{count}q"))
                if len(shown) != count or -1 not in shown:
                    raise ValueError("Missing floor or duplicate batch")
                if tank_return:
                    if frame == 1 and (abs(x - 112.5) > .1 or abs(z - 119.7) > .1 or rise != 0):
                        raise ValueError("The recording must begin at the opened cache")
                    if 10310 in shown or (frame <= 40 and not {208, 209} <= shown):
                        raise ValueError(f"Changed tank, broken board or looted cache at {frame}")
            shadow = tape.read(128 * 112)
            if guards is not None:
                feet, tiles = guards[frame - 1]
                if int(feet[0] > 0) + int(feet[2] > 0) != min(2, people - 1):
                    raise ValueError(f"Guard shadow count differs at frame {frame}")
                ground["guardBoots"].value = feet
                shadow += tiles
            textures["patrolShade"].write(shadow)
            eye = (ex, ey, ez)
            if engagement:
                for slot, stamp in enumerate(marks[frame - 1]):
                    ground[f"deathMark{slot}"].value = tuple(stamp)
            closeup = inspect_landing and 119 <= frame <= 173
            if closeup:
                # Reverse angle for inspection only. The in-game eye stays behind the bank.
                # Track the landing without moving either the guard or the cover.
                t = min(1., max(0., (frame - 126) / 28.))
                t = t*t*(3.-2.*t)
                eye = (75.41, 6.40, 104.17)
                dx, dy, dz = 74.57-.42*t-eye[0], 4.90-.65*t-eye[1], 102.35-.10*t-eye[2]
                yaw = np.degrees(np.arctan2(dx, -dz))
                pitch = np.degrees(np.arctan2(dy, np.hypot(dx, dz)))
                fov = 49.
            matrix = camera(eye, yaw, pitch, width / height)
            if distant or western or closeup:
                # Use the recorded vertical lens. Preserve camera position, near and far planes.
                matrix[:2] *= np.tan(np.radians(23.)) / np.tan(np.radians(fov / 2))
            for program in (ground, actors):
                program["eye"].value = eye
                program["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())
            # The yard and the signal deck have separate receiving planes.
            ground["boots"].value = (x, z) if rise == 0.0 else (-500., -500.)
            ground["deckBoots"].value = (x, z) if rise == 3.0 else (-500., -500.)
            if tank_return:
                sx, sz, radius, opacity = sounds[frame - 1]
                if opacity == 1 and np.hypot(sx - x, sz - z) > .16:
                    raise ValueError(f"Sound detached from player at {frame}")
                ground["soundRing"].value = (sx, sz, radius, opacity)
            planes = np.concatenate([matrix[3] + matrix[:3], matrix[3] - matrix[:3]])
            target.clear(1, 0, 1, 1, depth=1)
            deferred = []
            for box, vao, key in batches:
                if (route or trench) and key and key not in shown:
                    continue
                if key == 240 and door is not None:
                    # The moving leaf's local box follows its entity on Android.
                    rot = door[:3, :3]
                    box = np.r_[rot @ box[:3] + door[:3, 3], np.abs(rot) @ box[3:]]
                if not np.any(planes[:, :3] @ box[:3] + planes[:, 3] + np.abs(planes[:, :3]) @ box[3:] < 0):
                    if sights and key == focus:
                        deferred.append((key, vao))
                    elif trench and (key in (-3, -2, 240) or 230 <= key <= 238):
                        deferred.append((key, vao))
                    elif key == 240 and door is not None:
                        render_leaf(ground, vao, door)
                    else:
                        vao.render()
            if bank:
                if 203 not in shown or abs(z - 104.8) > .09 or abs(x - (75. - frame * 22 / limit)) > .16:
                    raise ValueError(f"Left the bank at {frame}")
            if bank or yard_pass or distant or western:
                poses = []
            if tank_return or low_trail or roll:
                # Save solid scene depth before adding the soldier, his rifle and any other actors.
                scene = np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)
            for i in range(people):
                weapon = tape.read(read(tape, ">H")[0]).decode()
                palette = np.frombuffer(tape.read(69 * 64), dtype=">f4")
                pose = palette.astype("f4").tobytes()
                if (tank_return or low_trail or roll) and i == 0:
                    player = pose
                if (low_trail or roll) and i == 0:
                    # The same HEAD joint and rest point used by LowSilhouetteTest.
                    head = palette.reshape(69, 4, 4)[5].T @ [0., 1.555, .005, 1.]
                    height_agl = head[1] - np.clip((142.5 - head[2]) / 6., 0., 4.)
                    if roll:
                        tumble.append(height_agl)
                    elif 55 <= frame <= 124:
                        if not .25 <= height_agl <= .50 or not 4.3 < np.hypot(x - ex, z - ez) < 5.1:
                            raise ValueError(f"Lost prone pose or close camera at {frame}")
                    if low_trail and 150 <= frame <= 170 and not .8 <= height_agl <= 1.20:
                        raise ValueError(f"Lost crouch at {frame}")
                    if 188 <= frame <= 205 and not 1.3 <= height_agl <= 1.8:
                        raise ValueError(f"Failed to stand at {frame}")
                if bank or yard_pass or distant or western:
                    poses.append(pose)
                if distant and tick >= 74 and i == 1:
                    background = target.read(components=3, alignment=1)
                if western:
                    line.before_actor(target, i)
                joints.write(pose)
                if i == 0 and weapon_frames is not None:
                    set_weapon_uniforms(actors, weapon_frames[frame - 1])
                if i == 0 and wraps is not None:
                    opacity, length = wraps[frame - 1]
                    actors["dressing"].value = (float(opacity), float(length), 0., 0.)
                level = draw_kit(equipment, weapon, i != 0)
                if i == 0 and wraps is not None:
                    actors["dressing"].value = (0., 0., 0., 0.)
                if i == 0 and weapon_frames is not None:
                    set_weapon_uniforms(actors, rest_weapon)
                if tank_return and not i and level != 1:
                    raise ValueError(f"Missing picked-up field pack at frame {frame}")
            if engagement or flare:
                offset = tape.tell()
                fire.draw(tape, matrix, target, tick)
                if flare and tick == 90:
                    burn = tape.getvalue()[offset:tape.tell()]
            if trench:
                subject = ("armoury", "signal")[frame - 1] if limit == 2 else None
                inspect_trench(target, deferred, width, height, subject)
            if sights:
                # Add the landmark last. Retain only pixels that survived the
                # depth of trees, sandbags, the other buildings and the patrol.
                (_, target_mesh), = deferred
                before = np.frombuffer(target.read(components=3, alignment=1), np.uint8)
                target_mesh.render()
                pixels = target.read(components=3, alignment=1)
                rgb = np.frombuffer(pixels, np.uint8)
                visible = np.any((rgb != before).reshape(height, width, 3), axis=2)
                rows, cols = np.nonzero(visible)
                name = ("south", "east", "roof")[frame-1]
                if len(rows) < 800:
                    raise ValueError(f"{name}: only {len(rows)} visible pixels")
                margin = min(rows.min(), height-1-rows.max(), cols.min(), width-1-cols.max())
                luma = rgb.reshape(height, width, 3)[visible] @ [.2126, .7152, .0722]
                contrast = np.ptp(np.percentile(luma, [10, 90]))
                print(name, "visible pixels", len(rows), "margin", margin, "p90-p10", round(contrast, 1))
                Image.frombytes("RGB", (width, height), pixels, "raw", "RGB", 0, -1).save(output / f"{name}.png")
                if margin < 20 or contrast < 18:
                    raise ValueError(f"{name}: clipped or low contrast landmark")
                continue
            pixels = target.read(components=3, alignment=1)
            if tank_return or low_trail or roll:
                # The encoded picture is already captured. Compare the isolated moving body
                # against the scenery at this exact tick, including the return past the feet.
                target.clear(depth=1)
                joints.write(player)
                equipment["soldier"].render()
                unladen = np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)
                body = unladen
                if tank_return:
                    equipment["ruck1"].render()
                    body = np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)
                    visible_pack.append(int(((body < unladen) & (body <= scene + .00015)).sum()))
                if low_trail and 55 <= frame <= 124:
                    rows, cols = np.nonzero(body.reshape(height, width) < 1.)
                    if not len(rows) or min(rows.min(), height - 1 - rows.max(), cols.min(),
                                            width - 1 - cols.max()) < 10:
                        raise ValueError(f"Clipped crawling soldier at {frame}")
                    crawl_pixels.append(int(((body < 1.) & (body <= scene + .00015)).sum()))
                if (body < 1).sum() < 350:
                    raise ValueError(f"Lost the returning soldier at {frame}")
                obscured.append(float(np.mean((body - scene)[body < 1] > .00015)))
            if bank:
                probes.append(bank_depth(target, snow, poses, joints, equipment, frame))
            if yard_pass:
                patrol_pixels.append(yard_visibility(target, poses, joints, equipment, tick))
            if western:
                line.inspect(target, equipment, joints, poses, pixels, frame)
            if distant and tick >= 74:
                if len(poses) != 2:
                    raise ValueError(f"Missing marksman at {tick}")
                finished = target.read(attachment=-1, components=1, dtype="f4")
                target.clear(depth=1)
                joints.write(poses[1])
                equipment["sentry"].render()
                depth = np.frombuffer(target.read(attachment=-1, components=1, dtype="f4"), np.float32)
                visible = (depth < 1.) & (depth == np.frombuffer(finished, np.float32))
                rows, _ = np.nonzero(visible.reshape(height, width))
                if len(rows):
                    # Compare exactly the body pixels against what they covered.
                    def luma(frame_bytes):
                        return np.frombuffer(frame_bytes, np.uint8).reshape(-1, 3)[visible] @ [.2126, .7152, .0722]
                    distant_contrast.append(float(np.median(np.abs(luma(pixels) - luma(background)))))
                distant_heights.append((len(rows), int(np.ptp(rows)) + 1 if len(rows) else 0))
            if route:
                # Check every rendered frame, including the cutaway transitions. A
                # sparse luma grid is sufficient to detect a full-screen exposure flash.
                rgb = np.frombuffer(pixels, dtype=np.uint8).reshape(height, width, 3)[::6, ::6]
                if np.any(np.all(rgb == [255, 0, 255], axis=2)):
                    raise ValueError(f"Uncovered sky or ground on frame {frame}")
                mean_y = float(rgb.mean(axis=(0, 1)) @ [.2126, .7152, .0722])
                if last_y is not None and abs(mean_y - last_y) > peak_step:
                    peak_step, peak_frame = abs(mean_y - last_y), frame
                last_y = mean_y
            if vista or trench:
                still = Image.frombytes("RGB", (width, height), pixels, "raw", "RGB", 0, -1)
                if vista:
                    still.save(output / f"view-{width}-{round(yaw)}.png")
                elif subject is None:
                    still.save(output)
                else:
                    still.save(output.with_name(f"{output.stem}-{subject}.png"))
                continue
            if (frame in {1, 90, 150, limit} or (route and frame % (30 if bunker or bank else 15) == 0)
                    or (roll and frame in (46, 49, 51, 52, 53, 55, 58, 64, 69))
                    or (engagement and frame in (19, 79, 81, 83, 122, 123, 124, 125, 126, 169, 203))
                    or (engagement and trace.stem == "landing" and frame in (130, 135, 139, 144, 149, 156, 159))
                    or (western and frame in (110, 121, 156, 173, 176))
                    or (distant and frame in (65, 69, 74))):
                still = Image.frombytes("RGB", (width, height), pixels, "raw", "RGB", 0, -1)
                still.save(output.with_name(f"{output.stem}-{frame}.png"))
            encoder.stdin.write(pixels)
        if vista or trench or sights:
            if tape.read(1):
                raise RuntimeError("Unexpected view count")
            return
        if route and tape.read(1):
            raise RuntimeError("Unexpected route frame count")
        if ascent and (last_rise != 3. or risers < 40):
            raise RuntimeError("The route skipped the stair or missed the roof")
        encoder.stdin.close()
        if encoder.wait():
            raise RuntimeError("Movie encoding failed")
        if engagement:
            fire.verify()
        if western:
            line.verify()
        if flare:
            lit = np.array(fire.counts[30:])
            if any(fire.active[:30]) or min(lit) < 8 or max(fire.active) > (256 if western else 48):
                raise ValueError("Missing or premature flare in the western view")
            print(f"Flare visible on {len(lit)} frames, {min(lit)} to {max(lit)} pixels, "
                  f"peak {max(fire.active)} quads")
            from night_flare import check_occlusion
            check_occlusion(target, ground, batches, fire, burn)
        if roll:
            low = min(tumble[45:60])
            print(f"Head over snow at entry, lowest point and recovery "
                  f"{tumble[44]:.3f}, {low:.3f}, {tumble[74]:.3f} m. Peak terrain overlap {max(obscured):.2%}")
            if not (.08 <= low < .65 and min(tumble[44], tumble[74]) > 1.20 and max(obscured) <= .05):
                raise ValueError("The shoulder roll did not clear the slope or return to standing")
        if low_trail:
            print(f"Crawling soldier visible over {min(crawl_pixels)} pixels or more, "
                  f"peak terrain overlap {max(obscured):.2%} at {1+np.argmax(obscured)}")
            if len(crawl_pixels) != 70 or min(crawl_pixels) < 2000 or max(obscured) > .05:
                raise ValueError("The trail lost the player")
        if tank_return:
            count = sum(v >= 100 for v in visible_pack)
            print(f"Pack visible over 100 pixels on {count}/{len(visible_pack)} frames")
            if count < 75:
                raise ValueError("Pack disappeared during the return")
            print(f"Peak body overlap {max(obscured):.2%} at {1 + np.argmax(obscured)}")
            if max(obscured) > .05:
                raise ValueError("The tank return lost the shoulder view")
        if bank:
            covered, blocked, exposed = map(np.array, zip(*probes))
            print(f"Peak player overlap {covered.max():.2%} at {1+covered.argmax()}, "
                  f"{(blocked > 0).sum()} poses behind snow, {(exposed > 0).sum()} with visible guards")
            if covered.max() > .05 or (blocked > 0).sum() < 10 or (exposed > 0).sum() < 10:
                raise ValueError("Insufficient guard occlusion or player visibility")
        if distant:
            pixels, heights = zip(*distant_heights)
            print(f"Marksman pixels {min(pixels)} to {max(pixels)}, height {min(heights)} to {max(heights)}")
            if len(heights) != 32 or min(pixels) < 40 or min(heights) < 20:
                raise ValueError("The magnified view lost the guard")
            print(f"Median marksman contrast {min(distant_contrast):.1f} to {max(distant_contrast):.1f} of 255")
            if min(distant_contrast) < 32:
                raise ValueError("The marksman blends into the wall")
        if yard_pass:
            pair = [min(counts[1:]) for counts in patrol_pixels if len(counts) == 3]
            close = [counts[1] for counts in patrol_pixels[990-758:1016-758]]
            print(f"Minimum player pixels {min(c[0] for c in patrol_pixels)}, "
                  f"sentry {min(c[1] for c in patrol_pixels)}, pair {min(pair)}, close pass {min(close)}")
            if len(pair) != 31 or min(pair) < 250 or min(close) < 800:
                raise ValueError("The camera lost a sentry during the pass")
        if route:
            print(f"Largest frame mean luma change {peak_step:.2f}/255 at frame {peak_frame}")
            if peak_step > 38:
                raise ValueError("Check the cutaway or exposure at that frame")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("trace", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--frames", type=int, default=210)
    parser.add_argument("--dressing", type=Path,
                        help="Optional sidecar of player opacity and length, two big-endian float32 values per frame")
    parser.add_argument("--weapon-uniforms", type=Path,
                        help="Optional matching sidecar of 20 big-endian float32 values per frame")
    parser.add_argument("--inspect-landing", action="store_true", help="Inspect the landing from across the snowbank")
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--roll-approach", action="store_true",
                      help="Run across the slope, roll and turn uphill in RollApproachTest")
    mode.add_argument("--western-line", action="store_true",
                      help="Follow the moving west group through the lit saddle")
    mode.add_argument("--flare", action="store_true",
                      help="Play the defence flare from FlareFlightTest with the west trench in view")
    mode.add_argument("--engagement", action="store_true",
                      help="Replay 210 live frames including the depth-tested shot stream from EngagementTest")
    mode.add_argument("--distant", action="store_true",
                      help="Show the assisted half turn and sight transition in DistantLookTest")
    mode.add_argument("--yard-pass", action="store_true",
                      help="Follow the crossing sentries from tick 758 through 1117 in YardPassTest")
    mode.add_argument("--low-trail", action="store_true",
                      help="Follow the first approach, crawl and return to standing in LowTrailTest")
    mode.add_argument("--bunker", action="store_true",
                      help="Replay all 420 frames from BunkerEntryTest, respecting the recorded visible set")
    mode.add_argument("--armoury", action="store_true",
                      help="Replay the snowbank approach and the north door from ArmouryPassageTest")
    mode.add_argument("--bank", action="store_true", help="Test guard depth along the full sheltered edge")
    mode.add_argument("--ascent", action="store_true",
                      help="Replay the 135-tick continuous stair take recorded after leaving the signal room")
    mode.add_argument("--tank-return", action="store_true",
                      help="Follow the loaded patrol from the opened cache to the signal roof")
    mode.add_argument("--rail", action="store_true",
                      help="Inspect the paused turn around the sixth tread recorded by RailTurnTest")
    mode.add_argument("--sights", action="store_true", help="Check the southern trench and two tank views")
    mode.add_argument("--trench", type=int, choices=[1280, 864],
                      help="Save a still from cover, or both ends of the west square-screen pan")
    mode.add_argument("--vista", type=int, choices=[1280, 864],
                        help="Draw the four 720-unit NightVistaTest stills into the output directory")
    opts = parser.parse_args()
    replay(opts.apk, opts.trace, opts.output, 420 if opts.bunker else opts.frames, opts.vista, opts.bunker,
           opts.trench, opts.ascent, opts.armoury, opts.bank, opts.rail, opts.sights, opts.tank_return,
           opts.low_trail, opts.yard_pass, opts.distant, opts.engagement, opts.roll_approach, opts.flare,
           opts.western_line, opts.inspect_landing, weapon_uniforms=opts.weapon_uniforms, dressing=opts.dressing)
