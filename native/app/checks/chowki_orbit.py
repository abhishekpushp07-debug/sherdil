"""Optional host check of baked geometry, camera and visibility. Uses Mesa EGL, not Android."""
import argparse
import io
import math
from pathlib import Path
import struct
from zipfile import ZipFile

import moderngl as gl
import numpy as np
from PIL import Image


def material(context):
    # Replace only the Filament input/output interface. The fragment body stays in valley.mat.
    path = Path(__file__).resolve().parents[1] / "materials" / "valley.mat"
    body = path.read_text().split("fragment {")[1].strip()[:-1]
    adapters = {
        "highp ": "",
        "materialParams.evening": "evening", "materialParams.boots": "boots",
        "materialParams.deckBoots": "deckBoots", "materialParams.flare": "flare",
        "materialParams.deathMark0": "deathMark0", "materialParams.deathMark1": "deathMark1",
        "materialParams.soundRing": "soundRing", "materialParams.guardBoots": "guardBoots",
        "void material(inout MaterialInputs material)": "void main()",
        "prepareMaterial(material);": "",
        "getUserWorldPosition()": "world",
        "getWorldPosition()": "world",
        "getWorldCameraPosition()": "eye",
        "getColor()": "tint",
        "getUV0()": "uv0",
        "material.baseColor": "if((opacity-.4)/max(fwidth(opacity),.001)+.5<=.4)discard; pixel",
    }
    for before, after in adapters.items():
        if before not in body:
            raise RuntimeError(f"Material interface changed at {before}")
        body = body.replace(before, after)
    return context.program(vertex_shader="""#version 330
        in vec3 point;
        in vec4 color;
        in vec2 texCoord;
        out vec2 uv0;
        out vec3 world;
        out vec4 tint;
        uniform mat4 m;
        uniform mat4 model = mat4(1.0);
        void main() {
            world=(model*vec4(point,1.)).xyz;
            gl_Position=m*vec4(world,1.);
            uv0=texCoord/65535.;
            tint=color;
        }
    """, fragment_shader="""#version 330
        in vec2 uv0;
        in vec3 world;
        in vec4 tint;
        out vec4 pixel;
        uniform float evening;
        uniform vec4 flare;
        uniform vec4 soundRing, guardBoots, deathMark0, deathMark1;
        uniform vec2 boots, deckBoots;
        uniform vec3 eye;
        uniform sampler2D materialParams_grain, materialParams_patrolShade, materialParams_trailLight,
            materialParams_timber, materialParams_masonry, materialParams_meadow, materialParams_gravel,
            materialParams_snowpack, materialParams_scree, materialParams_cliff, materialParams_bough, materialParams_canopy;
    """ + body)


def upload(ctx, program, apk, stream, mission=False):
    def asset(name):
        return apk.read("assets/materials/" + name)

    textures = {}
    grain = bytearray(256 * 256 * 2)
    grain[::2], grain[1::2] = asset("grain.r8"), asset("relief.r8")
    textures["grain"] = ctx.texture((256, 256), 2, bytes(grain))
    foliage = bytearray(256 * 256 * 4)
    for channel, name in enumerate(("bough", "sedge", "spruce", "runner")):
        foliage[channel::4] = asset(name + ".r8")
    textures["bough"] = ctx.texture((256, 256), 4, foliage)
    for name, w, h in (("canopy", 512, 704), ("trailLight", 768, 1152)):
        textures[name] = ctx.texture((w, h), 1, stream.read(w*h))
    photos = [("meadow", "snow_03" if mission else "grass_ground"), ("gravel", "rocky_trail"),
              ("cliff", "cliff_side"), ("scree", "aerial_rocks_02")]
    if mission:
        photos.extend((("snowpack", "snow_01"), ("timber", "rough_wood"), ("masonry", "old_stone_wall")))
    for name, jpg in photos:
        with Image.open(io.BytesIO(asset(jpg + ".jpg"))) as image:
            if image.size != (1024, 1024):
                raise ValueError(f"Unexpected dimensions for {jpg}: {image.size}")
            side = 1024 if name == "gravel" else 512
            image.draft("RGB", (side, side))
            if image.size != (side, side):
                raise ValueError(f"JPEG decoder did not downsample {jpg} to {side}")
            textures[name] = ctx.texture(image.size, 3, image.convert("RGB").tobytes())
    for unit, (name, texture) in enumerate(textures.items()):
        texture.build_mipmaps()
        if name in ("meadow", "gravel", "snowpack"):
            texture.anisotropy = 4.0
        if name in ("canopy", "bough", "trailLight"):
            texture.repeat_x = texture.repeat_y = False
        texture.use(unit)
        program["materialParams_" + name].value = unit
        if not mission and name == "meadow":
            program["materialParams_snowpack"].value = unit
        if not mission and name == "cliff":
            program["materialParams_timber"].value = unit
            program["materialParams_masonry"].value = unit
    if mission:
        unit = len(textures)
        shade = textures["patrolShade"] = ctx.texture((128, 112), 1, bytes(128 * 112))
        shade.repeat_x = shade.repeat_y = False
        shade.filter = (gl.LINEAR, gl.LINEAR)
        shade.use(unit)
        program["materialParams_patrolShade"].value = unit
    else:
        program["materialParams_patrolShade"].value = 0
    if len(textures) != (12 if mission else 8):
        raise RuntimeError("Unexpected number of distinct landscape textures")
    return textures


def camera(eye, bearing, pitch, aspect, mission=True):
    yaw, tilt = map(math.radians, (bearing, pitch))
    f = np.array([math.sin(yaw)*math.cos(tilt), math.sin(tilt), -math.cos(yaw)*math.cos(tilt)])
    u = np.array([math.cos(yaw), 0, math.sin(yaw)])
    view = np.eye(4)
    view[:3, :3] = np.stack([u, np.cross(u, f), -f])
    view[:3, 3] = -view[:3, :3] @ eye
    degrees = 46 if aspect > 1.35 else 54
    if mission and aspect < .75:
        degrees = 58
    zoom = 1 / math.tan(math.radians(degrees) / 2)
    near, far = .15, 1450
    return np.array([[zoom/aspect, 0, 0, 0], [0, zoom, 0, 0],
                     [0, 0, (far+near)/(near-far), 2*near*far/(near-far)], [0, 0, -1, 0]]) @ view


def mip_bytes(texture):
    # Android uploads RGBA8 even for JPEG. This counts texels before driver padding.
    w, h = texture.size
    channels = 4 if texture.components == 3 else texture.components
    size = 0
    while True:
        size += w * h * channels
        if w == 1 and h == 1:
            return size
        w, h = max(1, w//2), max(1, h//2)


def landscape(path, width, height, mission):
    context = gl.create_standalone_context(backend="egl")
    target = context.simple_framebuffer((width, height))
    target.use()
    context.enable(gl.DEPTH_TEST)
    program = material(context)
    batches = []
    name = "pehli" if mission else "chowki7"
    with ZipFile(path) as apk, apk.open(f"assets/landscape/{name}.bin") as stream:
        compiled = Path(__file__).resolve().parents[1] / "src/main/assets/materials/valley.filamat"
        if compiled.read_bytes() != apk.read("assets/materials/valley.filamat"):
            raise RuntimeError("Use matching APK and material revisions")
        if stream.read(4) != (b"SDN1" if mission else b"SDV3"):
            raise RuntimeError("Regenerate the landscape")
        heights = np.frombuffer(stream.read(81*111*4), dtype=">f4").reshape((111, 81))
        textures = upload(context, program, apk, stream, mission)
        for _ in range(int.from_bytes(stream.read(4), "big")):
            key = int.from_bytes(stream.read(8), "big", signed=True) if mission else 0
            bounds = np.array(struct.unpack(">6f", stream.read(24)))
            n, k = struct.unpack("<II", stream.read(8))
            raw = stream.read(n*20)
            vertices = context.buffer(raw)
            indices = context.buffer(stream.read(k*2))
            vao = context.vertex_array(program, [(vertices, "3f 4f1 2u2", "point", "color", "texCoord")],
                                       indices, index_element_size=2)
            batches.append((bounds, vao, k // 3, raw[15], key))

    return context, target, program, textures, heights, batches


def orbit(path, directory, width, height, mission=False):
    context, target, program, textures, heights, batches = landscape(path, width, height, mission)
    # Walk starts on the southeast triangle of cell (39,26) with u=.55 and v=.50.
    ne, sw, se = heights[26, 40], heights[27, 39], heights[27, 40]
    eye = np.array([79.1, se + .45*(sw-se) + .50*(ne-se) + 1.72, 53.0])
    bearing, pitch = 316, 7
    if mission:
        bearing, pitch = (335, 16-180/19) if width/height > 1.35 else (328, 12-180/19)
        angle = math.radians(10 - pitch)
        reach = 6.7 * math.cos(angle)
        eye = np.array([80.0 - math.sin(math.radians(bearing)) * reach,
                        0.75 + .9 + 6.7 * math.sin(angle),
                        138.0 + math.cos(math.radians(bearing)) * reach])
        program["evening"].value = 1.0
        program["boots"].value = (80., 138.)
    program["eye"].value = tuple(eye)
    directory.mkdir(exist_ok=True, parents=True)
    start = None
    visits = []
    storage = sum(128 * 112 if name == "patrolShade" else mip_bytes(t) for name, t in textures.items())
    # Android uses RGBA8 photos and foliage, RG8 grain, two mipmapped R8 light
    # fields and a single-level R8 patrol shadow. Survey aliases cost no extra bytes.
    if storage != (16_179_864 if mission else 11_971_228):
        raise RuntimeError(f"Unexpected Android landscape texture bytes: {storage}")
    for turn in range(0, 361, 45):
        matrix = camera(eye, bearing+turn, pitch, width/height, mission=mission)
        program["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())
        planes = np.concatenate([matrix[3]+matrix[:3], matrix[3]-matrix[:3]])
        images = []
        for cull in (False, True):
            target.clear(1, 0, 1, 1, depth=1)
            draws = triangles = 0
            for box, vao, count, _, _ in batches:
                if cull and np.any(planes[:, :3] @ box[:3] + planes[:, 3] + np.abs(planes[:, :3]) @ box[3:] < 0):
                    continue
                vao.render()
                draws += 1
                triangles += count
            images.append(target.read(components=3, alignment=1))
        if turn < 360:
            visits.append(f"{(bearing+turn)%360},{draws},{triangles},{storage}")
        frame = images[0]
        pixels = np.frombuffer(frame, dtype=np.uint8).reshape(-1, 3)
        if images[1] != frame or np.any(np.all(pixels == [255, 0, 255], axis=1)):
            raise RuntimeError(f"Missing pixels at turn {turn}")
        if turn == 0:
            start = frame
        if turn == 360 and start != frame:
            raise RuntimeError("Orbit did not close")
        image = Image.frombytes("RGB", (width, height), frame, "raw", "RGB", 0, -1)
        image.save(directory / f"turn-{turn:03d}.png")
    (directory / "submissions.csv").write_text(
        "bearing,host_draws,host_triangles,android_texture_payload_bytes\n" + "\n".join(visits) + "\n")
    print(f"{width}×{height} host orbit passed with {len(textures)} maps and {len(batches)} batches")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--size", default="640x360")
    parser.add_argument("--mission", action="store_true")
    args = parser.parse_args()
    orbit(args.apk, args.output, *map(int, args.size.split("x")), mission=args.mission)
