import { CatmullRomCurve3, Color, IcosahedronGeometry, SphereGeometry, TubeGeometry, Vector3 } from 'three';
import { grain, object, part, type Parts } from './object-geometry.ts';

const SLATE = new Color('#59616a');
const SHALE = new Color('#82796c');
const SNOW = new Color('#e2e9ec');
const HESSIAN = new Color('#847755');
const LINEN = new Color('#b2a488');

export function makeRock(radius: number, seed: number) {
  const parts: Parts = [];
  const shape = new IcosahedronGeometry(1, 9);
  const vertices = shape.getAttribute('position');
  for (let i = 0; i < vertices.count; i++) {
    const x = vertices.getX(i), y = vertices.getY(i), z = vertices.getZ(i);
    const ribs = Math.sin(7 * y - 2.4 * x + 3 * z + seed) * 0.041;
    const uneven = 0.865 + 0.074 * Math.sin(4 * x + 3 * z + seed) + ribs + 0.015 * grain(x, y, z, seed);
    const height = Math.max(0, y * 0.62 + 0.43 + 0.077 * Math.sin(5 * x - 3 * z + seed));
    vertices.setXYZ(i, (x * uneven + 0.09 * y) * radius, height * radius, (z * uneven * 0.94 - 0.09 * y) * radius);
  }
  shape.computeVertexNormals();
  part(parts, shape, (color, x, y, z, up) => {
    const noise = grain(x, y, z, seed);
    const stratum = 0.5 + 0.5 * Math.sin(42 * y / radius + 10 * x / radius - 6 * z / radius);
    const snow = Math.max(0, Math.min(1, (up + y / radius - 1.34 + 0.12 * noise) * 2.45));
    color.copy(SLATE).lerp(SHALE, 0.25 * stratum + 0.24 * noise).lerp(SNOW, snow);
    color.multiplyScalar(0.78 + 0.24 * noise + 0.12 * stratum);
  });
  return object(parts, 'Snow-dusted slate outcrop');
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
