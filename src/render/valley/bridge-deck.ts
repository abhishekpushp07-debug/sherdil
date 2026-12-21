import {
  BoxGeometry, BufferAttribute, DataTexture, LinearFilter, LinearMipmapLinearFilter, Mesh, MeshStandardMaterial,
  SRGBColorSpace,
} from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { hash, noise, smooth } from './land-noise.ts';

const overhang = 0.24;
const plankHeight = 0.17;
const deckSurface = 0.032;
export type Crossing = { width: number; north: number; south: number; seed: number };

function deckMap(width: number, span: number, seed: number, seams: number[][]): DataTexture {
  const size = 512;
  const data = new Uint8Array(size * size * 4);
  const length = span / seams.length;
  const stretch = width + overhang * 2;
  for (let v = 0; v < size; v++) {
    const z = span * (v + 0.5) / size;
    const row = Math.floor(z / length);
    const joints = seams[row]!;
    const crosswise = Math.abs(z - (row + 0.5) * length);
    const fromEnd = Math.min(z, span - z);
    const sweep = noise(seed, z * 0.17);
    const west = 2.3 + 6.6 * smooth((sweep - 0.30) * 2.0);
    const east = 2.5 + 5.4 * smooth((noise(seed + 17, z * 0.20) - 0.31) * 2.1);
    const tyreWander = (noise(z * 0.21, seed + 7) - 0.5) * 0.31;
    for (let u = 0; u < size; u++) {
      const x = stretch * (u + 0.5) / size - overhang;
      const column = joints.findIndex((right) => x < right) - 1;
      const left = joints[column]!, right = joints[column + 1]!;
      const lengthwise = Math.min(x - left, right - x);
      const edge = Math.max(west - x, east - (width - x));
      const fractured = (noise(x * 1.9, z * 2.3 + seed) - 0.5) * 1.62;
      const wind = (noise(x * 0.53 + z * 0.34, z * 0.38) - 0.5) * 2.3;
      const seam = 1 - smooth(Math.min(length * 0.5 - crosswise, lengthwise) / 0.089);
      const dust = smooth((edge + fractured + wind + 0.82) / 2.5);
      const bank = smooth((1.6 - fromEnd + fractured * 0.55) / 0.8);
      const packed = seam * smooth((edge + wind + 3.1) / 3.1) * 0.73;

      const fromTrack = Math.min(
        Math.abs(Math.abs(x - width * 0.36 - tyreWander) - 0.9),
        Math.abs(Math.abs(x - width * 0.65 + tyreWander) - 0.9),
      );
      const wear = (1 - smooth((fromTrack - 0.11) / 0.36)) * (0.64 + noise(x, z * 0.47) * 0.36);
      const snow = Math.max(dust, bank, packed) * (1 - wear * 0.81);
      const fibre = noise((x - left) * 0.81, z * 31 + noise(x * 0.5, z * 3) * 0.45);
      const broad = noise(x * 0.42, z * 0.56 + seed);
      const speckle = hash(u, v);
      const age = hash(row * 9 + column, seed);
      const nail = 1 - smooth(Math.hypot(lengthwise - 0.17, crosswise - length * 0.27) / 0.063);
      const wetWood = (0.78 + age * 0.21 + broad * 0.20 + fibre * 0.18 + speckle * 0.05)
        * (1 - wear * 0.23) * (1 - nail * 0.53) * (1 - seam * 0.09);
      const ice = 0.84 + 0.12 * broad + speckle * 0.09;

      const i = (v * size + u) * 4;
      data[i] = (83 + age * 24) * wetWood * (1 - snow) + 219 * ice * snow;
      data[i + 1] = (68 + age * 22) * wetWood * (1 - snow) + 228 * ice * snow;
      data[i + 2] = (56 + age * 19) * wetWood * (1 - snow) + 234 * ice * snow;
      data[i + 3] = 255;
    }
  }
  const map = new DataTexture(data, size, size);
  map.colorSpace = SRGBColorSpace;
  map.minFilter = LinearMipmapLinearFilter;
  map.magFilter = LinearFilter;
  map.anisotropy = 4;
  map.generateMipmaps = true;
  map.needsUpdate = true;
  return map;
}

export function timberDeck({ width, north, south, seed }: Crossing): Mesh {
  const span = south - north;
  const rows = Math.ceil(span / 0.53);
  const rowLength = span / rows;
  const stretch = width + overhang * 2;
  const seams = Array.from({ length: rows }, (_, row) => [
    -overhang,
    ...Array.from({ length: 4 }, (_, j) => -overhang + stretch * (j + 1) / 5 + (hash(row, j + seed) - 0.5) * 2.6),
    width + overhang,
  ]);
  const parts: BoxGeometry[] = [];
  for (const [row, joints] of seams.entries()) {
    const z = north + rowLength * (row + 0.5);
    for (let j = 1; j < joints.length; j++) {
      const left = joints[j - 1]!, right = joints[j]!;
      const plank = new BoxGeometry(right - left - 0.011, plankHeight, rowLength - 0.014)
        .translate((right + left) / 2, deckSurface - plankHeight / 2, z);
      const position = plank.getAttribute('position');
      const uv = plank.getAttribute('uv');
      const normals = plank.getAttribute('normal');
      const colors = new Float32Array(position.count * 3);
      for (let i = 0; i < position.count; i++) {
        uv.setXY(i, (position.getX(i) + overhang) / stretch, (position.getZ(i) - north) / span);
        const tint = normals.getY(i) > 0 ? 1 : 0.67;
        colors.fill(tint, i * 3, i * 3 + 3);
      }
      plank.setAttribute('color', new BufferAttribute(colors, 3));
      parts.push(plank);
    }
  }
  const geometry = mergeGeometries(parts);
  for (const plank of parts) plank.dispose();
  const map = deckMap(width, span, seed, seams);
  const deck = new Mesh(geometry, new MeshStandardMaterial({ map, bumpMap: map, bumpScale: 0.018, roughness: 0.93, vertexColors: true }));
  deck.receiveShadow = true;
  deck.name = 'Weathered timber deck';
  return deck;
}
