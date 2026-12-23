"""Replay the native ShotMesh stream using the checked-in transparent material."""
from pathlib import Path

import moderngl as gl
import numpy as np

from night_assets import read


class ShotLayer:
    def __init__(self, ctx):
        self.ctx = ctx
        self.counts = []
        self.active = []
        shader = (Path(__file__).resolve().parents[1] / "materials/shot.mat").read_text()
        body = shader.split("prepareMaterial(material);")[1].split("}")[0]
        body = body.replace("getUV0()", "uv").replace("getColor()", "vcolor").replace("material.baseColor", "result")
        self.program = ctx.program(vertex_shader="""#version 330
            uniform mat4 m;
            in vec3 position;
            in vec4 color;
            in uvec2 texel;
            out vec4 vcolor;
            out vec2 uv;
            void main() {
                vcolor = color;
                uv = vec2(texel) / 65535.;
                gl_Position = m * vec4(position, 1.);
            }
        """, fragment_shader="""#version 330
            in vec4 vcolor;
            in vec2 uv;
            out vec4 result;
            void main() {
        """ + body + "}")
        self.vertices = ctx.buffer(reserve=256 * 80)
        indices = 4 * np.arange(256)[:, None] + np.array([0, 1, 2, 2, 1, 3])
        self.indices = ctx.buffer(indices.astype("<u2").tobytes())
        self.quads = ctx.vertex_array(self.program,
            [(self.vertices, "3f 4f1 2u2", "position", "color", "texel")],
            self.indices, index_element_size=2)

    def draw(self, tape, matrix, target, tick):
        count, = read(tape, ">I")
        if count > 256:
            raise ValueError(f"Too many shot quads at {tick}")
        self.active.append(count)
        if not count:
            self.counts.append(0)
            return
        raw = tape.read(80 * count)
        if len(raw) != 80 * count:
            raise ValueError(f"Truncated shot stream at {tick}")
        self.vertices.write(raw)
        self.program["m"].write(np.ascontiguousarray(matrix.T, dtype="f4").tobytes())
        before = target.read(components=3, alignment=1)
        self.ctx.enable(gl.BLEND)
        self.ctx.blend_func = gl.ONE, gl.ONE_MINUS_SRC_ALPHA
        self.ctx.depth_func = "<="
        target.depth_mask = False
        self.quads.render(vertices=count * 6)
        target.depth_mask = True
        self.ctx.depth_func = "<"
        self.ctx.disable(gl.BLEND)
        after = target.read(components=3, alignment=1)
        change = np.frombuffer(after, np.uint8).astype(np.int16) - np.frombuffer(before, np.uint8)
        self.counts.append(int((np.abs(change).reshape(-1, 3).max(axis=1) >= 12).sum()))

    def verify(self):
        active = np.count_nonzero(self.active)
        visible = np.count_nonzero(np.array(self.counts) >= 4)
        print(f"Shot buffers on {active} frames, visible on {visible}, "
              f"peak {max(self.counts)} pixels at frame {np.argmax(self.counts) + 1}")
        if active < 50 or visible < 30 or max(self.counts) < 100 or active == len(self.active):
            raise ValueError("Expected visible fire and a quiet interval")
