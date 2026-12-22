import {
  BufferGeometry, CatmullRomCurve3, Color, Float32BufferAttribute, Mesh, MeshStandardMaterial,
  SphereGeometry, TubeGeometry, Vector3, type Texture,
} from 'three';
import { smooth } from './land-noise.ts';
import { grain, object, part, type Parts } from './object-geometry.ts';

const SLATE = new Color('#5d6572');
const SHALE = new Color('#ac9074');
const SNOW = new Color('#e2e9ec');
const HESSIAN = new Color('#847755');
const LINEN = new Color('#b2a488');

// A weathered block and two smaller split shoulders share one footprint and material.
const BLOCK = [[0, .88], [.2, 1], [.61, .91], [.81, .77], [.9, .69], [.99, .42]] as const;
const SPLINTER = [[0, .94], [.7, .92], [.96, .56]] as const;

export function makeRock(radius: number, seed: number, granite?: Texture) {
  const pos: number[] = [], normals: number[] = [], colors: number[] = [], uv: number[] = [];
  const normal = new Vector3(), edge = new Vector3(), tint = new Color();
  const height = .73 + .39 * grain(1, 0, 4, seed);
  const slope = .55 * (grain(9, 0, 4, seed) - .5);
  const turn = Math.PI * 2 * grain(5, 0, 4, seed);
  const warmth = .34 * grain(6, 0, 4, seed);

  function facet(a: Vector3, b: Vector3, c: Vector3, cx: number, cz: number, h: number, cap: boolean): void {
    normal.subVectors(b, a).cross(edge.subVectors(c, a)).normalize();
    const up = normal.y;
    // Project along the dominant face axis to keep the stone grain off grazing angles.
    const side = Math.abs(normal.x) > Math.abs(normal.z);
    for (const { x, y, z } of [a, b, c]) {
      const fleck = grain(x, y, z, seed);
      const bed = y - slope * x + .06 * z;
      const layer = .5 + .5 * Math.sin(23 * bed + 1.6 * fleck);
      const snow = smooth((.16 * up + (bed + slope * cx - .06 * cz) / h + .16 * fleck - .82) * 3.2);
      tint.copy(SLATE).lerp(SHALE, warmth + .3 * layer + .22 * fleck);
      tint.multiplyScalar((.71 + .39 * fleck + .28 * layer) * (.63 + .37 * smooth(y * 4)));
      tint.lerp(SNOW, snow).multiplyScalar(1 + .18 * snow);
      // Retain the broken planes, rounding the exposed edges where powder collects.
      edge.set(x - cx, 1.6 * (y / h - .55), z - cz).normalize();
      edge.lerp(normal, .58 - .42 * snow).normalize();
      pos.push(x * radius, y * radius, z * radius);
      normals.push(edge.x, edge.y, edge.z);
      colors.push(tint.r, tint.g, tint.b);
      // Let the upper mip levels blur the mineral relief under the powder.
      const scale = radius * (cap ? 16 : .55);
      uv.push(seed * .19 + (cap || !side ? x : z) * scale, seed * .17 + (cap ? z : bed) * scale);
    }
  }

  function block(part: number, sides: number, angle: number, offset: number, width: number, h: number): void {
    const cx = offset * Math.cos(angle), cz = offset * Math.sin(angle);
    const dx = width * .27 * Math.cos(turn), dz = width * .27 * Math.sin(turn);
    const profile = part ? SPLINTER : BLOCK;
    const rings = profile.map(([level, span], row) => Array.from({ length: sides }, (_, i) => {
      const phase = angle + (i + .44 * grain(i, part, 1, seed)) * Math.PI * 2 / sides;
      const fracture = grain(i, part, 2, seed) - .5;
      const chip = grain(i, part, row + 3, seed) - .5;
      const reach = width * span * (1 + .32 * fracture + (.21 - .14 * level) * chip);
      const x = cx + reach * Math.cos(phase) - dx * level;
      const z = cz + reach * Math.sin(phase) * .91 - dz * level;
      const extent = Math.max(1, Math.hypot(x, z) / .998);
      const tilt = slope * (x - cx) - .06 * (z - cz) + .13 * h * fracture;
      return new Vector3(x / extent, level * (h + tilt) + .09 * h * chip * Math.sin(Math.PI * level), z / extent);
    }));
    for (let row = 1; row < rings.length; row++) {
      const lower = rings[row - 1]!, upper = rings[row]!;
      const cap = row === rings.length - 1;
      for (let i = 0; i < sides; i++) {
        const next = (i + 1) % sides;
        facet(lower[i]!, upper[i]!, lower[next]!, cx, cz, h, cap);
        facet(lower[next]!, upper[i]!, upper[next]!, cx, cz, h, cap);
      }
    }
    const rim = rings.at(-1)!;
    const crown = new Vector3(cx - dx, h * 1.02 - slope * dx + .06 * dz, cz - dz);
    for (let i = 0; i < sides; i++) facet(crown, rim[(i + 1) % sides]!, rim[i]!, cx, cz, h, true);
  }
  block(0, 9, turn, 0, .91, height);
  block(1, 5, turn, .58, .45, height * (.42 + .43 * grain(3, 0, 4, seed)));
  block(2, 5, .27 + grain(8, 0, 4, seed) * 2.6, .72, .36, height * (.26 + .25 * grain(4, 0, 4, seed)));

  const geometry = new BufferGeometry();
  geometry.setAttribute('position', new Float32BufferAttribute(pos, 3));
  geometry.setAttribute('color', new Float32BufferAttribute(colors, 3));
  geometry.setAttribute('uv', new Float32BufferAttribute(uv, 2));
  geometry.setAttribute('normal', new Float32BufferAttribute(normals, 3));
  const mesh = new Mesh(geometry, new MeshStandardMaterial({
    vertexColors: true, roughness: 0.96, map: granite ?? null, bumpMap: granite ?? null, bumpScale: 0.16,
  }));
  mesh.castShadow = mesh.receiveShadow = true;
  mesh.name = 'Snow-dusted slate outcrop';
  return mesh;
}

export function bag(parts: Parts, size: number, x: number, y: number, z: number, angle: number, seed: number, compact = false): void {
  const fill = new SphereGeometry(1, compact ? 10 : 18, compact ? 6 : 12);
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
  const trim = new TubeGeometry(new CatmullRomCurve3(seam, true), compact ? 12 : 20, 0.008 * size, compact ? 3 : 4, true);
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
