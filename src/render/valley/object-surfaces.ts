import { CatmullRomCurve3, Color, PlaneGeometry, TubeGeometry, Vector3 } from 'three';
import { grain, link, object, part, type Parts } from './object-geometry.ts';

const ICE_BLUE = new Color('#619cb5');
const ICE_PALE = new Color('#b5d4e4');
const RIME = new Color('#e1edf0');

export function makeIce(radius: number, seed: number) {
  const parts: Parts = [];
  const ice = new PlaneGeometry(2, 2, 26, 26).rotateX(-Math.PI / 2);
  const vertices = ice.getAttribute('position');
  for (let i = 0; i < vertices.count; i++) {
    const x = vertices.getX(i), z = vertices.getZ(i);
    const contour = 0.91 + 0.052 * Math.sin(8 * x - 2 * z + seed) + 0.02 * Math.cos(11 * z + seed);
    const px = x * Math.sqrt(1 - z * z / 2) * radius * contour;
    const pz = z * Math.sqrt(1 - x * x / 2) * radius * contour * 0.78;
    vertices.setXYZ(i, px, 0.019, pz);
  }
  part(parts, ice, (color, x, y, z) => {
    const n = grain(x, y, z, seed);
    const streak = 0.5 + 0.5 * Math.sin(12 * x / radius + 17 * z / radius);
    const edge = Math.hypot(x / radius, z / (radius * 0.78));
    const crust = Math.max(0, Math.min(1, (edge - 0.74) * 6 + 0.17 * n));
    color.copy(ICE_BLUE).lerp(ICE_PALE, 0.27 + 0.35 * n + 0.21 * streak).lerp(RIME, crust);
  });

  const fractures = [
    [[-0.71, 0.10], [-0.35, 0.17], [-0.19, 0.086], [0.19, 0.1], [0.39, -0.15], [0.70, -0.27]],
    [[-0.21, -0.53], [-0.26, -0.32], [-0.15, -0.14], [-0.19, 0.086]],
    [[0.19, 0.1], [0.32, 0.27], [0.31, 0.35], [0.47, 0.47]],
  ] as const;
  for (const crack of fractures) {
    const path = new CatmullRomCurve3(crack.map(([x, z]) => new Vector3(x * radius, 0.026, z * radius)), false, 'catmullrom', 0.19);
    part(parts, new TubeGeometry(path, 18, 0.0036 * radius, 4, false), '#accbd8');
  }
  const mesh = object(parts, 'Fractured blue ice', 0.27, 0.08);
  mesh.castShadow = false;
  return mesh;
}

export function makeWire(radius: number, seed: number) {
  const r = radius;
  const parts: Parts = [];
  for (const x of [-0.82, -0.29, 0.28, 0.82]) {
    const lean = 0.08 * grain(x, 0, 0, seed) - 0.04;
    link(parts, [x * r, 0, 0.087 * r], [(x + lean) * r, 0.45 * r, 0.065 * r], 0.028 * r, '#655847', 5);
    link(parts, [x * r, 0.41 * r, 0.06 * r], [(x + lean) * r, 0.447 * r, 0.064 * r], 0.03 * r, '#999181', 5);
  }
  const coil = Array.from({ length: 115 }, (_, i) => {
    const turn = i / 114;
    const angle = turn * 12.75 * Math.PI + seed;
    return new Vector3((-0.87 + 1.74 * turn) * r, (0.207 + Math.sin(angle) * 0.188) * r, Math.cos(angle) * 0.169 * r);
  });
  part(parts, new TubeGeometry(new CatmullRomCurve3(coil), 142, 0.0058 * r, 5, false), '#65635d');
  for (const y of [0.16, 0.34]) link(parts, [-0.81 * r, y * r, 0.08 * r], [0.82 * r, y * r, 0.08 * r], 0.0046 * r, '#7e7e78');
  for (let i = 3; i < coil.length; i += 7) {
    const point = coil[i];
    if (!point) continue;
    const dx = (i % 2 ? 0.019 : -0.019) * r;
    const dy = 0.028 * r;
    link(parts, [point.x - dx, point.y - dy * 0.55, point.z - 0.014 * r],
      [point.x + dx, point.y + dy, point.z + 0.014 * r], 0.0035 * r, '#8a8274', 4);
  }
  return object(parts, 'Weathered concertina wire', 0.65, 0.27);
}
