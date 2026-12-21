import { Bone, BufferGeometry, Color, Float32BufferAttribute, Uint16BufferAttribute, Vector3 } from 'three';

export type Point = [number, number, number];
type Ring = [y: number, width: number, depth: number, z?: number, x?: number];
const curve = (v: number, power: number) => Math.sign(v) * Math.abs(v) ** power;

// Work in local joint axes. Bake each part once in bind space into a single indexed skin.
export function tailor(bones: Bone[], detail: boolean) {
  const positions: number[] = [], colors: number[] = [], uv: number[] = [], indices: number[] = [];
  const joints: number[] = [], weights: number[] = [];
  const offset = new Vector3(), color = new Color();
  let joint = 0;

  function bind(bone: Bone, tint: number) {
    offset.setFromMatrixPosition(bone.matrixWorld);
    joint = bones.indexOf(bone);
    color.setHex(tint);
  }

  function vertex(x: number, y: number, z: number, light: number, u: number, v: number) {
    positions.push(offset.x + x, offset.y + y, offset.z + z);
    colors.push(color.r * light, color.g * light, color.b * light);
    joints.push(joint, 0, 0, 0);
    weights.push(1, 0, 0, 0);
    uv.push(u, v);
  }

  function stitch(base: number, count: number) {
    for (let i = 0; i < count; i++) {
      const a = base + i, b = a + count + 1;
      indices.push(a, b, a + 1, a + 1, b, b + 1);
    }
  }

  // Elliptical horizontal sections, bottom to top. Values are half-widths in metres.
  function loft(bone: Bone, tint: number, rings: Ring[], power = 1, cloth = false, count = detail ? 20 : 9) {
    bind(bone, tint);
    for (let j = 0; j < rings.length; j++) {
      const [y, w, d, z = 0, x = 0] = rings[j]!;
      const base = positions.length / 3;
      for (let i = 0; i <= count; i++) {
        const a = (i / count) * 2 * Math.PI;
        const wrinkle = cloth && detail ? Math.sin(3 * a + j * 1.7) * Math.sin(6 * a - j) : 0;
        const r = 1 + 0.036 * wrinkle;
        const light = (j === 0 ? 0.64 : j === 1 ? 0.84 : 1) + 0.12 * wrinkle;
        vertex(x + w * curve(Math.cos(a), power) * r, y + 0.006 * wrinkle,
          z + d * curve(Math.sin(a), power) * r, light, cloth ? i / count : 0, cloth ? y * 2.1 : 0);
      }
      if (j > 0) stitch(base - count - 1, count);
    }
  }

  function geometry() {
    const result = new BufferGeometry();
    result.setAttribute('position', new Float32BufferAttribute(positions, 3));
    result.setAttribute('color', new Float32BufferAttribute(colors, 3));
    result.setAttribute('uv', new Float32BufferAttribute(uv, 2));
    result.setAttribute('skinIndex', new Uint16BufferAttribute(joints, 4));
    result.setAttribute('skinWeight', new Float32BufferAttribute(weights, 4));
    result.setIndex(indices);
    result.computeVertexNormals();
    return result;
  }
  return { loft, geometry, detail };
}

export type Tailor = ReturnType<typeof tailor>;
