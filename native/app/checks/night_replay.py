"""Draw a host-only animation proof from the Android unit test's camera and bone trace."""
from argparse import ArgumentParser
from contextlib import nullcontext
from io import BytesIO
from pathlib import Path
import struct
import subprocess
from zipfile import ZipFile

import moderngl as gl
import numpy as np
from PIL import Image

from chowki_orbit import camera, material, upload
from night_assets import read


def cloth(ctx):
    # Keep the deformation and lighting expressions from the app. The host uses absolute
    # coordinates where the Android engine applies its camera-relative model transform.
    src = (Path(__file__).resolve().parents[1] / "materials/patrol.mat").read_text()
    vertex, fragment = src.split("vertex {", 1)[1].split("fragment {")
    vertex = vertex.strip()[:-1].replace("highp ", "").replace(
        "void materialVertex(inout MaterialVertexInputs material)", "void main()")
    vertex = vertex.replace("getPosition()", "point").replace("getCustom0()", "joints")
    vertex = vertex.replace("getCustom1()", "vec4(weights) / 65535.0")
    vertex = vertex.replace("material.worldPosition = getWorldFromModelMatrix() * vec4(p, 1.0);",
                            "tint = color; atWorld = p; gl_Position = m * vec4(p, 1.0);")
    fragment = fragment.strip()[:-1].replace("highp ", "").replace(
        "void material(inout MaterialInputs material)", "void main()")
    fragment = fragment.replace("prepareMaterial(material);", "").replace("getWorldPosition()", "atWorld")
    fragment = fragment.replace("getWorldCameraPosition()", "eye").replace("getColor()", "tint")
    fragment = fragment.replace("material.baseColor", "pixel")
    return ctx.program(vertex_shader="""#version 330
        in vec3 point;
        in vec4 color, joints;
        in uvec4 weights;
        uniform mat4 m;
        uniform sampler2D materialParams_joints;
        out vec3 atWorld;
        out vec4 tint;
    """ + vertex, fragment_shader="""#version 330
        in vec3 atWorld;
        in vec4 tint;
        uniform vec3 eye;
        out vec4 pixel;
    """ + fragment)


def replay(apk, trace, output, limit, vista=None):
    width, height = (vista, 720) if vista else (960, 540)
    if vista:
        # NightVistaTest records four independent views of one instant.
        if trace.name != f"vista-{width}.bin":
            raise ValueError("Use the matching width from NightVistaTest")
        limit = 4
        output.mkdir(parents=True, exist_ok=True)
    ctx = gl.create_standalone_context(backend="egl")
    target = ctx.simple_framebuffer((width, height))
    target.use()
    ctx.enable(gl.DEPTH_TEST)
    ground = material(ctx)
    actors = cloth(ctx)
    batches, equipment = [], {}
    with ZipFile(apk) as package:
        for name in ("valley", "patrol"):
            path = "assets/materials/" + name + ".filamat"
            if package.read(path) != (Path(__file__).resolve().parents[1] / "src/main" / path).read_bytes():
                raise RuntimeError("Check out the revision used to build the APK")
        stream = BytesIO(package.read("assets/landscape/pehli.bin"))
        if stream.read(4) != b"SDN1":
            raise RuntimeError("Unexpected scene")
        stream.read(8991 * 4)
        textures = upload(ctx, ground, package, stream, mission=True)
        ground["evening"].value = 1.0
        for _ in range(read(stream, ">I")[0]):
            key, *bounds = read(stream, ">q6f")
            n, k = read(stream, "<II")
            vertices = ctx.buffer(stream.read(n * 20))
            indices = ctx.buffer(stream.read(k * 2))
            vao = ctx.vertex_array(ground, [(vertices, "3f 4f1 2u2", "point", "color", "texCoord")],
                                   indices, index_element_size=2)
            batches.append((np.array(bounds), vao))
        for name in package.namelist():
            if not name.startswith("assets/patrol/") or not name.endswith(".bin"):
                continue
            mesh = BytesIO(package.read(name))
            header, count, n, k = read(mesh, ">4sIII")
            assert header == b"SDA1" and count == 69
            vertices = ctx.buffer(mesh.read(n * 28))
            indices = ctx.buffer(mesh.read(k * 2))
            equipment[Path(name).stem] = ctx.vertex_array(actors,
                [(vertices, "3f 4f1 4f1 4u2", "point", "color", "joints", "weights")],
                indices, index_element_size=2)
    joints = ctx.texture((4, 69), 4, dtype="f4")
    joints.filter = (gl.NEAREST, gl.NEAREST)
    joints.use(len(textures))
    actors["materialParams_joints"].value = len(textures)
    writer = nullcontext(None) if vista else subprocess.Popen([
        "ffmpeg", "-v", "error", "-nostdin", "-f", "rawvideo", "-pix_fmt", "rgb24",
        "-s", f"{width}x{height}", "-r", "30", "-i", "-", "-vf", "vflip", "-c:v", "libx264",
        "-threads", "2", "-crf", "16", "-preset", "fast", "-pix_fmt", "yuv420p", "-movflags",
        "+faststart", "-n", str(output)
    ], stdin=subprocess.PIPE)
    with BytesIO(trace.read_bytes()) as tape, writer as encoder:
        for frame in range(1, limit + 1):
            tick, ex, ey, ez, yaw, pitch, x, z, people = read(tape, ">I7fI")
            assert tick == frame and 1 <= people <= 3
            textures["patrolShade"].write(tape.read(128 * 112))
            eye = (ex, ey, ez)
            matrix = camera(eye, yaw, pitch, width / height)
            for program in (ground, actors):
                program["eye"].value = eye
                program["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())
            ground["boots"].value = (x, z)
            planes = np.concatenate([matrix[3] + matrix[:3], matrix[3] - matrix[:3]])
            target.clear(1, 0, 1, 1, depth=1)
            for box, vao in batches:
                if not np.any(planes[:, :3] @ box[:3] + planes[:, 3] + np.abs(planes[:, :3]) @ box[3:] < 0):
                    vao.render()
            for i in range(people):
                weapon = tape.read(read(tape, ">H")[0]).decode()
                palette = np.frombuffer(tape.read(69 * 64), dtype=">f4")
                joints.write(palette.astype("f4").tobytes())
                equipment["sentry" if i else "soldier"].render()
                equipment[weapon].render()
            pixels = target.read(components=3, alignment=1)
            if vista:
                still = Image.frombytes("RGB", (width, height), pixels, "raw", "RGB", 0, -1)
                still.save(output / f"view-{width}-{round(yaw)}.png")
                continue
            if frame in {1, 90, 150, limit}:
                still = Image.frombytes("RGB", (width, height), pixels, "raw", "RGB", 0, -1)
                still.save(output.with_name(f"{output.stem}-{frame}.png"))
            encoder.stdin.write(pixels)
        if vista:
            if tape.read(1):
                raise RuntimeError("Unexpected view count")
            return
        encoder.stdin.close()
        if encoder.wait():
            raise RuntimeError("Movie encoding failed")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("trace", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--frames", type=int, default=210)
    parser.add_argument("--vista", type=int, choices=[1280, 864],
                        help="Draw the four 720-unit NightVistaTest stills into the output directory")
    opts = parser.parse_args()
    replay(opts.apk, opts.trace, opts.output, opts.frames, opts.vista)
