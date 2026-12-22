import {
  BufferAttribute, BufferGeometry, Color, DataTexture, DoubleSide, InstancedMesh, LinearFilter,
  LinearMipmapLinearFilter, MeshLambertMaterial, Object3D, SRGBColorSpace, type Mesh,
} from 'three';
import { hash } from './land-noise.ts';
import { relief } from './land-relief.ts';

// One needle spray per radial bough. Keep gaps between the lateral twigs and catch snow on top.
function needles(): DataTexture {
  const data = new Uint8Array(256 * 128 * 4);
  function stroke(x: number, y: number, dx: number, dy: number, r: number, color: number): void {
    const steps = Math.ceil(Math.hypot(dx, dy));
    for (let k = 0; k <= steps; k++) {
      const px = Math.round(x + dx * k / steps), py = Math.round(y + dy * k / steps);
      for (let u = px - r; u <= px + r; u++) for (let v = py - r; v <= py + r; v++) {
        if (u < 0 || u >= 256 || v < 0 || v >= 128) continue;
        const i = 4 * (u + v * 256);
        data[i] = color >> 16;
        data[i + 1] = color >> 8;
        data[i + 2] = color;
        data[i + 3] = 255;
      }
    }
  }
  let seed = 0;
  const rand = () => hash(++seed, 118);
  for (let i = 0; i < 48; i++) {
    const t = i / 48;
    const x = t * 239, y = 77 - 22 * Math.sin(t * 2.9);
    const above = i % 2 === 0;
    const length = (.42 + rand() * .58) * (1 - t * .93);
    const dx = 5 + length * (16 + 39 * rand());
    const dy = (above ? 45 : -58) * length;
    stroke(x, y, dx, dy, 1, 0x253835);
    for (let j = 0; j < 19; j++) {
      const f = rand();
      const col = above && rand() < .47 ? 0xf8f9f4 : rand() < .42 ? 0x628f74 : 0x3c6552;
      stroke(x + dx * f, y + dy * f, 1 + rand() * 9, (rand() - .5) * 25, above ? 1 : 0, col);
    }
  }
  // A white texel island lets the tapering trunk share the same material and draw.
  stroke(1, 1, 13, 0, 8, 0xffffff);
  const map = new DataTexture(data, 256, 128);
  map.colorSpace = SRGBColorSpace;
  map.generateMipmaps = true;
  map.minFilter = LinearMipmapLinearFilter;
  map.magFilter = LinearFilter;
  map.needsUpdate = true;
  return map;
}

function pine(): BufferGeometry {
  const pos: number[] = [], uv: number[] = [], colors: number[] = [], faces: number[] = [];
  const tau = Math.PI * 2;
  for (let i = 0; i < 6; i++) {
    const x = Math.sin(i * tau / 6), z = Math.cos(i * tau / 6);
    pos.push(x * .012, -.18, z * .012, x * .0014, 1.005, z * .0014);
    uv.push(.03, .035, .03, .035);
    colors.push(.065, .04, .027, .15, .095, .07);
    const a = i * 2, b = (a + 2) % 12;
    faces.push(a, b, a + 1, b, b + 1, a + 1);
  }
  for (let i = 0; i < 78; i++) {
    const t = i / 78, h = .116 + t * .875 + .023 * (hash(i, 314) - .5);
    const a = i * 2.4 + hash(i, 348) * 1.92;
    const dx = Math.sin(a), dz = Math.cos(a);
    const span = (.019 + .19 * (1 - t)) * (.53 + hash(i, 14) * .6);
    const down = span * (.13 - .51 * t + .39 * hash(i, 4));
    const lift = .016 + span * .42;
    const fan = span * (i % 2 ? .39 : -.39);
    const bx = dx * span, bz = dz * span;
    const j = pos.length / 3;
    pos.push(-dz * fan * .045, h - lift * .6, dx * fan * .045,
      bx - dz * fan, h - down - lift, bz + dx * fan,
      dz * fan * .045, h + lift * .6, -dx * fan * .045,
      bx + dz * fan, h - down + lift, bz - dx * fan);
    uv.push(0, .09, 1, .09, 0, 1, 1, 1);
    const light = .78 + 1.31 * hash(i, 59) + .53 * t;
    for (const s of [.14, light * .64, .55, light]) colors.push(s, s, s);
    faces.push(j, j + 1, j + 2, j + 1, j + 3, j + 2);
  }
  const geometry = new BufferGeometry();
  geometry.setAttribute('position', new BufferAttribute(new Float32Array(pos), 3));
  geometry.setAttribute('color', new BufferAttribute(new Float32Array(colors), 3));
  geometry.setAttribute('uv', new BufferAttribute(new Float32Array(uv), 2));
  geometry.setIndex(faces);
  geometry.computeVertexNormals();
  return geometry;
}

// Soft ground contact and morning shadow baked into the nearby snow vertices once.
function shade(ground: Mesh[], pines: InstancedMesh): void {
  const cells = new Map<number, { x: number; z: number; h: number }[]>();
  const key = (x: number, z: number) => Math.floor(x / 8) * 1024 + Math.floor(z / 8);
  const m = pines.instanceMatrix.array;
  for (let i = 0; i < m.length; i += 16) {
    const tree = { x: m[i + 12]!, z: m[i + 14]!, h: m[i + 5]! };
    const start = -.3 * tree.h, end = .9 * tree.h + 8;
    for (let x = start; x < end; x += 8) for (let z = start; z < end; z += 8) {
      const k = key(tree.x + x, tree.z + z);
      if (!cells.has(k)) cells.set(k, []);
      cells.get(k)!.push(tree);
    }
  }
  for (const mesh of ground) {
    const pos = mesh.geometry.getAttribute('position'), color = mesh.geometry.getAttribute('color');
    for (let i = 0; i < pos.count; i++) {
      const x = pos.getX(i), z = pos.getZ(i);
      const near = cells.get(key(x, z));
      if (!near) continue;
      let f = 0;
      for (const tree of near) {
        const dx = (x - tree.x) / tree.h, dz = (z - tree.z) / tree.h;
        const t = Math.min(.63, Math.max(0, (dx + dz) * .5));
        f = Math.max(f, (.76 - .57 * t) * (1 - ((dx - t) ** 2 + (dz - t) ** 2) * 14));
      }
      color.setXYZ(i, color.getX(i) * (1 - f), color.getY(i) * (1 - .88 * f), color.getZ(i) * (1 - .72 * f));
    }
  }
}

export function pines(width: number, depth: number, ground: Mesh[]): InstancedMesh<BufferGeometry, MeshLambertMaterial> {
  const material = new MeshLambertMaterial({ map: needles(), alphaTest: .37, vertexColors: true, side: DoubleSide });
  const count = Math.min(250, Math.ceil(depth * 1.1)) + 148;
  const mesh = new InstancedMesh(pine(), material, count);
  const tree = new Object3D(), tint = new Color();
  for (let i = 0; i < count; i++) {
    const side = i % 2 ? -1 : 1, center = width / 2;
    let x: number, z: number, h: number;
    if (i < 28) {
      z = -78 - hash(i, 619) * 30;
      x = center + (hash(i, 88) - .5) * 33;
      h = 1.7 + hash(i, 605) * 3;
    } else if (i < 148) {
      z = -5 - hash(i, 61) * 73;
      x = center + side * (3.85 - .114 * z + hash(i, 14) ** 2 * 13) + Math.sin(z * .082) * 1.85;
      h = 2.4 + hash(i, 143) ** 1.35 * 6;
    } else {
      z = hash(i, 205) * (depth + 3);
      x = center + side * (center + 3.65 + hash(i, 522) * 8);
      h = 3.7 + hash(i, 85) * 6;
    }
    const ground = Math.max(0, relief(x, z, width, depth) - .18);
    const girth = h * (.74 + hash(i, 62) * .52);
    tree.position.set(x, ground, z);
    tree.rotation.set(0, i * 2.4, (hash(i, 14) - .5) * .085);
    tree.scale.set(girth, h, girth);
    tree.updateMatrix();
    mesh.setMatrixAt(i, tree.matrix);
    mesh.setColorAt(i, tint.setRGB(.77 + hash(i, 9) * .24, 1.1 + hash(i, 6) * .3, .9 + hash(i, 8) * .27));
  }
  shade(ground, mesh);
  mesh.name = 'Valley pines';
  return mesh;
}
