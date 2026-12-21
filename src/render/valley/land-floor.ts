import { BufferAttribute, BufferGeometry, Color, DoubleSide, Mesh, MeshStandardMaterial, PlaneGeometry } from 'three';
import { grain, tile } from './land-grain.ts';
import { hash, noise, smooth } from './land-noise.ts';

const height = (x: number, z: number) => (noise(x * .7, z * .7) - .5) * .035;

function thaw(x: number, z: number): number {
  const banks = noise(x * .21, z * .16);
  const trace = noise(x * .73, z * .65) + .42 * noise(x * 1.6, z * 1.6);
  return smooth((banks * .64 + trace * .3 - .57) * 6);
}

export function floor(width: number, depth: number): Mesh {
  const span = width + 20, length = depth + 56;
  const spacing = Math.max(.32, Math.sqrt(span * length / 24000));
  const geometry = new PlaneGeometry(span, length, Math.ceil(span / spacing), Math.ceil(length / spacing));
  geometry.rotateX(-Math.PI / 2);
  geometry.translate(width / 2, 0, depth / 2);
  const pos = geometry.getAttribute('position'), uv = geometry.getAttribute('uv');
  const colors = new Float32Array(pos.count * 3);
  const snow = new Color(0xe7f3fe), shade = new Color(0x98b3d0), earth = new Color(0x83694e);
  const color = new Color();
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i), z = pos.getZ(i);
    const edge = Math.max(-x, x - width, -z * .46, (z - depth) * .46);
    const fringe = smooth((edge - spacing) / 8);
    pos.setY(i, height(x, z) + fringe * (noise(x * .4, z * .4) - .35) * .68);
    uv.setXY(i, (x + .241 * z) / 13.4, (z - .241 * x) / 13.4);
    const drift = noise(x * .41, z * .74);
    color.copy(snow).lerp(shade, .6 * drift).lerp(earth, (.42 + hash(i, 9) * .37) * thaw(x, z) * (1 - fringe));
    color.multiplyScalar(.85 + hash(i, 12) * .24).toArray(colors, i * 3);
  }
  geometry.setAttribute('color', new BufferAttribute(colors, 3));
  geometry.computeVertexNormals();
  const map = grain(512, (u, v) => {
    const crystal = tile(u, v, 512);
    const drift = tile(u, v, 8) + tile(u, v, 16) * .45;
    const ripples = tile(u + drift * .013, v * 2 + drift * .06, 32);
    const grit = tile(u, v, 128) + tile(u, v, 256) * .65 + crystal * .4;
    const dirt = smooth((grit * .43 + drift * .45 + .36 * ripples - 1.16) * 7);
    const wind = smooth((.3 - ripples) * 3);
    return .7 + .16 * drift + .14 * ripples + .28 * (crystal - .5) - .64 * dirt - .13 * wind;
  });
  map.anisotropy = 4;
  const mesh = new Mesh(geometry, new MeshStandardMaterial({ map, bumpMap: map, bumpScale: .17, vertexColors: true }));
  mesh.receiveShadow = true;
  mesh.name = 'Valley floor';
  return mesh;
}

export function scatter(width: number, depth: number): Mesh {
  const pos: number[] = [], colors: number[] = [], indices: number[] = [];
  const color = new Color();
  const count = Math.min(2700, Math.ceil((width + 6) * (depth + 6) * 1.8));
  for (let i = 0; i < count; i++) {
    const x = hash(i, 123) * (width + 6) - 3;
    const z = hash(i, 234) * (depth + 6) - 3;
    const y = height(x, z) - .018;
    const exposed = thaw(x, z);
    const start = pos.length / 3;
    if (hash(i, 412) < .2 + .4 * exposed) {
      const r = .05 + hash(i, 29) ** 3 * .15;
      color.setHex(hash(i, 21) > .5 ? 0x615447 : 0x4e5559).multiplyScalar(.72 + hash(i, 13));
      for (let k = 0; k < 5; k++) {
        const a = k * Math.PI * .4 + i;
        const dx = Math.sin(a) * r, dz = Math.cos(a) * r;
        const ledge = .26 + .48 * hash(i, k);
        pos.push(x + dx, y - .012, z + dz * .74,
          x + dx * ledge - .13 * r, y + r * (.43 + .34 * hash(k, i)), z + dz * ledge * .69);
        colors.push(color.r * .22, color.g * .22, color.b * .22, color.r, color.g, color.b);
        const j = start + k * 2, m = start + (k + 1) % 5 * 2;
        indices.push(j, m, j + 1, m, m + 1, j + 1);
      }
      for (let k = 3; k < 9; k += 2) indices.push(start + 1, start + k, start + k + 2);
    } else if (exposed > .34) {
      color.setHex(hash(i, 33) > .4 ? 0xb08d55 : 0x8d8c51);
      for (let k = 0; k < 11; k++) {
        const a = i + k * 2.4;
        const dx = Math.cos(a), dz = Math.sin(a);
        const r = .014 + .08 * hash(i, k);
        const bx = x + r * dx, bz = z + r * dz;
        const base = pos.length / 3;
        pos.push(bx - dz * .012, y, bz + dx * .012, bx + dz * .012, y, bz - dx * .012,
          bx + r * dx * 1.25 - .035, y + .045 + hash(k, i) * .132, bz + r * dz * 1.25);
        colors.push(.07, .045, .02, .07, .045, .02, color.r, color.g, color.b);
        indices.push(base, base + 1, base + 2);
      }
    }
  }
  const geometry = new BufferGeometry();
  geometry.setAttribute('position', new BufferAttribute(new Float32Array(pos), 3));
  geometry.setAttribute('color', new BufferAttribute(new Float32Array(colors), 3));
  geometry.setIndex(indices);
  geometry.computeVertexNormals();
  const mesh = new Mesh(geometry, new MeshStandardMaterial({ vertexColors: true, flatShading: true, side: DoubleSide }));
  mesh.name = 'Scree and grass';
  return mesh;
}
