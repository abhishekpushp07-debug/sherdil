import {
  BufferGeometry, CatmullRomCurve3, Color, Float32BufferAttribute, Mesh, MeshStandardMaterial,
  SphereGeometry, TubeGeometry, Vector3, type Texture,
} from 'three';
import { grain, object, part, type Parts } from './object-geometry.ts';

const SLATE = new Color('#62656a');
const SHALE = new Color('#958579');
const SNOW = new Color('#e2e9ec');
const HESSIAN = new Color('#847755');
const LINEN = new Color('#b2a488');

// Broken beds narrow into an offset summit. Close pairs leave a shelf where powder can lodge.
const ROCK_BEDS = [
  [0, 0.72], [0.11, 0.96], [0.32, 0.93], [0.42, 0.90],
  [0.49, 0.79], [0.53, 0.70], [0.77, 0.61], [0.93, 0.47], [0.98, 0.32],
] as const;

export function makeRock(radius: number, seed: number, granite?: Texture) {
  const sides = 9;
  const turn = grain(5, 0, 4, seed) * Math.PI * 2;
  const rings = ROCK_BEDS.map(([height, width], bed) => Array.from({ length: sides }, (_, side) => {
    const angle = turn + side * 2 * Math.PI / sides + (grain(3, side, 1, seed) - 0.5) * 0.36;
    const fracture = grain(4, side, 0, seed) - 0.5;
    const intact = (1 + Math.sin(angle - turn + 0.85)) / 2;
    const shoulder = bed === 5 ? 0.15 : bed === 6 ? 0.105 : bed === 4 || bed === 7 ? 0.045 : 0;
    const edge = (width + shoulder * intact) * (0.95 + 0.15 * fracture + 0.09 * (grain(1, side, bed, seed) - 0.5));
    const x = Math.cos(angle) * edge - height * 0.19;
    const z = Math.sin(angle) * edge * 0.84 - height * 0.08;
    const extent = Math.max(1, Math.hypot(x, z) / 0.998);
    const tilt = 0.18 * x - 0.12 * z + 0.11 * fracture;
    return new Vector3(x / extent, height + Math.min(1, height * 4) * tilt, z / extent);
  }));

  const pos: number[] = [], colors: number[] = [], uv: number[] = [];
  const normal = new Vector3(), edge = new Vector3(), tint = new Color();
  function facet(a: Vector3, b: Vector3, c: Vector3, bed: number, cap = false): void {
    normal.subVectors(b, a).cross(edge.subVectors(c, a)).normalize();
    const up = normal.y;
    for (const { x, y, z } of [a, b, c]) {
      const grainy = grain(x, y, z, seed);
      const layer = Math.sin(38 * (y - 0.18 * x + 0.12 * z) + 3 * grainy);
      const shelf = bed === 4 || bed === 5;
      const shelter = shelf ? 0.18 * Math.sin(4 * x + 6 * z + seed * 0.23) - 0.015 : 0;
      const drift = up + 0.11 * grainy + 0.22 * y + 0.19 * z + shelter;
      const snow = Math.max(0, Math.min(1, (drift - 0.71) * 3.9));
      tint.copy(SLATE).lerp(SHALE, 0.29 + 0.21 * layer + 0.21 * grainy);
      tint.multiplyScalar(0.87 + 0.21 * grainy - (bed === 3 ? 0.15 : 0));
      tint.lerp(SNOW, snow * (0.84 + grainy * 0.16));
      pos.push(x * radius, y * radius, z * radius);
      colors.push(tint.r, tint.g, tint.b);
      uv.push(seed * 0.19 + (x * 0.81 + z * 0.48) * radius * 0.62,
        seed * 0.17 + (cap ? z : y - 0.18 * x + 0.12 * z) * radius * 0.7);
    }
  }

  for (let bed = 0; bed < rings.length - 1; bed++) {
    const lower = rings[bed]!, upper = rings[bed + 1]!;
    for (let side = 0; side < sides; side++) {
      const next = (side + 1) % sides;
      facet(lower[side]!, upper[side]!, lower[next]!, bed);
      facet(lower[next]!, upper[side]!, upper[next]!, bed);
    }
  }
  const rim = rings.at(-1)!;
  const crown = new Vector3(-0.24, 1.015, -0.04);
  for (let i = 0; i < sides; i++) facet(crown, rim[(i + 1) % sides]!, rim[i]!, rings.length - 1, true);

  const geometry = new BufferGeometry();
  geometry.setAttribute('position', new Float32BufferAttribute(pos, 3));
  geometry.setAttribute('color', new Float32BufferAttribute(colors, 3));
  geometry.setAttribute('uv', new Float32BufferAttribute(uv, 2));
  geometry.computeVertexNormals();
  const mesh = new Mesh(geometry, new MeshStandardMaterial({
    vertexColors: true, roughness: 0.96, map: granite ?? null, bumpMap: granite ?? null, bumpScale: 0.095,
  }));
  mesh.castShadow = mesh.receiveShadow = true;
  mesh.name = 'Snow-dusted slate outcrop';
  return mesh;
}

function bag(parts: Parts, size: number, x: number, y: number, z: number, angle: number, seed: number): void {
  const fill = new SphereGeometry(1, 18, 12);
  const points = fill.getAttribute('position');
  const power = (n: number, p: number): number => Math.sign(n) * Math.pow(Math.abs(n), p);
  for (let i = 0; i < points.count; i++) {
    const px = points.getX(i), py = points.getY(i), pz = points.getZ(i);
    const lump = 0.96 + 0.04 * Math.sin(14 * px + 2 * pz + seed) + 0.04 * grain(px, py, pz, seed);
    points.setXYZ(i, power(px, 0.57) * 0.34 * size, py * 0.13 * size * lump, power(pz, 0.66) * 0.225 * size * lump);
  }
  fill.computeVertexNormals();
  fill.rotateY(angle).translate(x, y, z);
  part(parts, fill, (color, u, v, w, up) => {
    const n = grain(u, v, w, seed);
    const snow = Math.max(0, up - 0.62) * (v > 0.4 * size ? 0.57 : 0.14);
    color.copy(HESSIAN).lerp(LINEN, 0.25 + 0.48 * n).lerp(SNOW, snow).multiplyScalar(0.87 + n * 0.2);
  });

  const seam = Array.from({ length: 16 }, (_, i) => {
    const a = i * Math.PI / 8;
    return new Vector3(0.331 * size * power(Math.cos(a), 0.57), 0, 0.22 * size * power(Math.sin(a), 0.66));
  });
  const trim = new TubeGeometry(new CatmullRomCurve3(seam, true), 20, 0.008 * size, 4, true);
  part(parts, trim.rotateY(angle).translate(x, y, z), '#756750');
}

export function makeSandbags(radius: number, seed: number) {
  const parts: Parts = [];
  for (let row = 0; row < 3; row++) {
    const offsets = row === 0 ? [-0.59, 0, 0.59] : row === 1 ? [-0.36, 0.32] : [-0.32, 0.35];
    for (const offset of offsets) {
      const x = offset * radius;
      const y = (0.13 + row * 0.211) * radius;
      const z = (0.12 - Math.abs(offset) * 0.32 + row * 0.008) * radius;
      bag(parts, radius, x, y, z, offset * 0.35 - row * 0.035, seed + row * 11 + offset);
    }
  }
  return object(parts, 'Stacked hessian sandbags');
}
