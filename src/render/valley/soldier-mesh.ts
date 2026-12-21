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
  function loft(bone: Bone, tint: number, rings: Ring[], power = 1, cloth = false, count = detail ? 20 : 8, weave = false) {
    bind(bone, tint);
    for (let j = 0; j < rings.length; j++) {
      const [y, w, d, z = 0, x = 0] = rings[j]!;
      const base = positions.length / 3;
      for (let i = 0; i <= count; i++) {
        const a = (i / count) * 2 * Math.PI;
        const wrinkle = cloth && detail && w > 0.04 ? Math.sin(3 * a + j * 1.7) * Math.sin(6 * a - j) : 0;
        const r = 1 + 0.036 * wrinkle;
        const light = (j === 0 ? 0.64 : j === 1 ? 0.84 : 1) + 0.12 * wrinkle;
        vertex(x + w * curve(Math.cos(a), power) * r, y + 0.006 * wrinkle,
          z + d * curve(Math.sin(a), power) * r, light, cloth ? i / count * 0.49 + 0.005 : weave ? 0.51 + i / count * 0.48 : 0,
          cloth ? y * 2.1 : weave ? y * 3 : 0);
      }
      if (j > 0) stitch(base - count - 1, count);
    }
  }

  function pad(bone: Bone, tint: number, [x,y,z]: Point, [width,height,depth]: Point, soft = false) {
    const w = width / 2, h = height / 2, d = depth / 2;
    if (!detail) {
      loft(bone, tint, [[y-h,0,0,z,x],[y-h,w,d,z,x],[y+h,w,d,z,x],[y+h,0,0,z,x]],0.43,false,8);
      return;
    }
    const edge = Math.min(h, w, d) * (soft ? 0.56 : 0.18);
    loft(bone, tint, [[y-h, 0, 0, z, x], [y-h, w-edge, d-edge, z, x], [y-h+edge, w, d, z, x],
      [y+h-edge, w, d, z, x], [y+h, w-edge, d-edge, z, x], [y+h, 0, 0, z, x]],
      soft ? 0.48 : 0.24, false, soft ? 16 : 10, soft);
  }

  const axis = new Vector3(), u = new Vector3(), v = new Vector3();
  function tube(bone: Bone, tint: number, a: Point, b: Point, radius: number, count = detail ? 8 : 5) {
    bind(bone, tint);
    axis.set(b[0]-a[0], b[1]-a[1], b[2]-a[2]).normalize();
    if (Math.abs(axis.z) > 0.9) u.set(0, 1, 0);
    else u.set(0, 0, 1);
    u.cross(axis).normalize();
    v.crossVectors(u, axis);
    const start = positions.length / 3;
    for (const p of [a, b]) {
      for (let i = 0; i <= count; i++) {
        const angle = i * 2 * Math.PI / count, c = Math.cos(angle)*radius, s = Math.sin(angle)*radius;
        vertex(p[0]+u.x*c+v.x*s, p[1]+u.y*c+v.y*s, p[2]+u.z*c+v.z*s, 1, 0, 0);
      }
    }
    stitch(start, count);
    for (let i = 1; i < count - 1; i++) {
      indices.push(start, start+i, start+i+1);
      const end = start + count + 1;
      indices.push(end, end+i+1, end+i);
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
  return { loft, pad, tube, geometry, detail };
}

export type Tailor = ReturnType<typeof tailor>;
