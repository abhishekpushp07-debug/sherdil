"""Check each moving weapon group in isolation using the APK's actual patrol vertex stream."""
import argparse
from pathlib import Path
from struct import pack, unpack_from
from zipfile import ZipFile

import moderngl as gl
import numpy as np

from night_replay import cloth, rig_mesh, set_weapon_uniforms


def group(raw, role):
    magic, joints, count, size = unpack_from(">4sIII", raw)
    assert magic == b"SDA1" and joints == 69
    end = 16 + count * 28
    roles = np.frombuffer(raw[16:end], "u1").reshape(-1, 28)[:, 15]
    faces = np.frombuffer(raw[end:], "<u2").reshape(-1, 3)
    assert faces.size == size
    bits = roles[faces] == role
    assert np.array_equal(bits.any(axis=1), bits.all(axis=1))
    subset = faces[bits[:, 0]]
    assert len(subset)
    return pack(">4sIII", magic, joints, count, subset.size) + raw[16:end] + subset.tobytes()


def inspect(apk):
    ctx = gl.create_standalone_context(backend="egl")
    program = cloth(ctx)
    target = ctx.simple_framebuffer((600, 400))
    target.use()
    ctx.enable(gl.DEPTH_TEST)
    texture = ctx.texture((4, 69), 4, data=np.tile(np.eye(4, dtype="f4"), (69, 1, 1)).tobytes(), dtype="f4")
    texture.use()
    program["materialParams_joints"].value = 0
    # One millimetre per pixel, looking along the grip's X axis.
    view = np.array([[0, 0, 1/.30, .4], [0, 1/.20, 0, 0], [-1, 0, 0, 0], [0, 0, 0, 1]], dtype="f4")
    program["m"].write(view.T.tobytes())
    program["eye"].value = (2, 0, 0)
    rest = np.zeros(20, dtype="f4")
    carried = rest.copy()
    carried[13] = -.080
    carried[15] = 1.
    operated = rest.copy()
    operated[19] = .080

    def mask(mesh, state):
        set_weapon_uniforms(program, state)
        target.clear(0, 0, 0, 0)
        mesh.render()
        pixels = np.frombuffer(target.read(components=4), "u1").reshape(400, 600, 4)
        return pixels[:, :, 3] > 0

    with ZipFile(apk) as package:
        material = "assets/materials/patrol.filamat"
        assert package.read(material) == (Path(__file__).resolve().parents[1] / "src/main" / material).read_bytes()
        for gun in ("insas", "ak", "pistol", "shotgun", "sniper", "lmg"):
            raw = package.read("assets/patrol/" + gun + ".bin")
            roles = [128, 120] if gun in ("insas", "ak", "pistol") else [128, 112]
            if gun in ("sniper", "lmg"):
                roles.append(124)
            for role in roles:
                mesh = rig_mesh(ctx, program, group(raw, role))
                idle = mask(mesh, rest)
                held = mask(mesh, carried)
                action = mask(mesh, operated)
                assert np.array_equal(idle, mask(mesh, rest)), (gun, role, "failed to reset")
                if role == 112:
                    assert not idle.any() and not action.any() and held.sum() > 150, (gun, "phantom round")
                else:
                    assert idle.sum() > 150, (gun, role, "not visible")
                    assert np.array_equal(held, idle) == (role != 120), (gun, role, "box")
                    assert np.array_equal(action, idle) == (role != 124), (gun, role, "action")
                    if role in (120, 124):
                        moved = held if role == 120 else action
                        delta = np.argwhere(moved).mean(axis=0) - np.argwhere(idle).mean(axis=0)
                        expected = [-80., 0.] if role == 120 else [0., 80.]
                        assert np.allclose(delta, expected, atol=1), (gun, role, delta)
                mesh.release()
            print(gun, "independent groups", roles, "reset exactly")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    inspect(parser.parse_args().apk)
