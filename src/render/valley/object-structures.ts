import { BoxGeometry, Color, CylinderGeometry, MathUtils, PlaneGeometry, TorusGeometry } from 'three';
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js';
import { block, grain, link, object, part, type Paint, type Parts } from './object-geometry.ts';

export { makePost } from './outpost.ts';

const FROST = new Color('#dbe4e9');
const STEEL = new Color('#52584a');
const RUST = new Color('#7a5039');
const GLASS_DASH = new Color('#293534');
const GLASS_SKY = new Color('#748b98');

type WindowSurface = (u: number, v: number, depth: number) => readonly [number, number, number];

// The slim gasket and the baked sky reflection share the truck's opaque mesh.
function cabWindow(parts: Parts, r: number, surface: WindowSurface): void {
  for (const pane of [false, true]) {
    const plane = new PlaneGeometry(1, 1, 1, pane ? 3 : 1);
    const vertices = plane.getAttribute('position');
    for (let i = 0; i < vertices.count; i++) {
      const u = vertices.getX(i) * (pane ? 0.945 : 1);
      const v = vertices.getY(i) * (pane ? 0.87 : 1);
      const [x, y, z] = surface(u, v, pane ? 0.002 : 0);
      vertices.setXYZ(i, x * r, y * r, z * r);
    }
    plane.computeVertexNormals();
    part(parts, plane, pane ? (color, x, y) => {
      const sky = MathUtils.smoothstep((y - 0.015 * x) / r, 0.678, 0.803);
      color.copy(GLASS_DASH).lerp(GLASS_SKY, sky);
    } : '#242b28');
  }
}

export function makeTruck(radius: number, seed: number) {
  const r = radius;
  const parts: Parts = [];
  const weathered: Paint = (color, x, y, z, up) => {
    const n = grain(x, y, z, seed);
    const flake = 0.5 + 0.5 * Math.sin(31 * x + 27 * z - 18 * y);
    color.copy(STEEL).lerp(RUST, 0.15 + 0.45 * flake * n);
    color.multiplyScalar(0.72 + 0.27 * n);
    if (up > 0.8) color.lerp(FROST, 0.12 + 0.44 * n);
  };
  block(parts, [0.86 * r, 0.16 * r, 1.66 * r], [0, 0.24 * r, 0], '#242725');
  for (const side of [-1, 1]) {
    for (const z of [-0.60, 0.53]) {
      const wheel = new CylinderGeometry(0.215 * r, 0.215 * r, 0.15 * r, 18).rotateZ(Math.PI / 2);
      part(parts, wheel.translate(side * 0.43 * r, 0.215 * r, z * r), '#252727');
      const hub = new CylinderGeometry(0.113 * r, 0.113 * r, 0.024 * r, 14).rotateZ(Math.PI / 2);
      part(parts, hub.translate(side * 0.51 * r, 0.215 * r, z * r), '#6d6555');
      const nut = new CylinderGeometry(0.038 * r, 0.038 * r, 0.032 * r, 8).rotateZ(Math.PI / 2);
      part(parts, nut.translate(side * 0.524 * r, 0.215 * r, z * r), '#363a36');
    }
  }

  const rounded = (w: number, h: number, d: number, y: number, z: number): void => {
    part(parts, new RoundedBoxGeometry(w * r, h * r, d * r, 2, 0.040 * r).translate(0, y * r, z * r), weathered);
  };
  rounded(0.91, 0.27, 0.42, 0.445, -0.64);
  const cab = new RoundedBoxGeometry(0.86 * r, 0.48 * r, 0.43 * r, 2, 0.045 * r);
  const cabVertices = cab.getAttribute('position');
  for (let i = 0; i < cabVertices.count; i++) {
    const high = (cabVertices.getY(i) / r + 0.24) / 0.48;
    cabVertices.setX(i, cabVertices.getX(i) * (1 - 0.042 * high));
    cabVertices.setZ(i, cabVertices.getZ(i) + 0.075 * r * high);
  }
  cab.computeVertexNormals();
  part(parts, cab.translate(0, 0.68 * r, -0.26 * r), weathered);
  block(parts, [0.84 * r, 0.045 * r, 0.90 * r], [0, 0.39 * r, 0.43 * r], '#585042');
  for (const z of [0.19, 0.41, 0.63, 0.83]) {
    for (const side of [-1, 1]) {
      block(parts, [0.044 * r, 0.29 * r, 0.064 * r], [side * 0.46 * r, 0.516 * r, z * r], weathered);
    }
  }
  const cabRise = (y: number): number => (y - 0.44) / 0.48;
  const windscreenZ = (y: number): number => -0.481 + 0.075 * cabRise(y);
  for (const side of [-1, 1]) {
    block(parts, [0.055 * r, 0.20 * r, 0.84 * r], [side * 0.433 * r, 0.51 * r, 0.45 * r], weathered);
    cabWindow(parts, r, (u, v, depth) => {
      const y = 0.753 + 0.176 * v;
      const z = -0.213 - side * u * (0.258 - 0.062 * v) + 0.028 * v;
      return [side * (0.436 - 0.018 * cabRise(y) + depth), y, z];
    });
    block(parts, [0.028 * r, 0.022 * r, 0.064 * r], [side * 0.438 * r, 0.597 * r, -0.14 * r], '#8b8070');
    cabWindow(parts, r, (u, v, depth) => {
      const y = 0.761 + 0.183 * v;
      return [side * (0.166 - 0.014 * v) - u * (0.318 - 0.018 * v), y, windscreenZ(y) - depth];
    });
    link(parts, [side * 0.075 * r, 0.692 * r, (windscreenZ(0.692) - 0.007) * r],
      [side * 0.241 * r, 0.731 * r, (windscreenZ(0.731) - 0.007) * r], 0.005 * r, '#383b34', 4);
    const lamp = new CylinderGeometry(0.056 * r, 0.056 * r, 0.027 * r, 12).rotateX(Math.PI / 2);
    part(parts, lamp.translate(side * 0.334 * r, 0.481 * r, -0.853 * r), side > 0 ? '#b5b2a0' : '#444643');
  }
  const hatch = new BoxGeometry(0.84 * r, 0.19 * r, 0.035 * r).rotateX(-0.23);
  part(parts, hatch.translate(0, 0.48 * r, 0.875 * r), weathered);

  cabWindow(parts, r, (u, v, depth) => {
    const y = 0.775 + 0.153 * v;
    return [u * (0.52 - 0.024 * v), y, -0.039 + 0.075 * cabRise(y) + depth];
  });
  // Open canvas hoops and a pair of crates above the tailgate.
  for (const z of [0.19, 0.83]) {
    const hoop = new TorusGeometry(0.455 * r, 0.016 * r, 3, 8, Math.PI).scale(1, 0.52, 1);
    part(parts, hoop.translate(0, 0.645 * r, z * r), '#73745f');
  }
  block(parts, [0.36 * r, 0.28 * r, 0.30 * r], [0.19 * r, 0.55 * r, 0.66 * r], '#8a7354');
  block(parts, [0.32 * r, 0.35 * r, 0.24 * r], [-0.14 * r, 0.585 * r, 0.42 * r], '#77715b');
  for (const x of [0.08, 0.29]) {
    block(parts, [0.034 * r, 0.22 * r, 0.012 * r], [x * r, 0.59 * r, 0.815 * r], '#57594a');
    block(parts, [0.034 * r, 0.012 * r, 0.30 * r], [x * r, 0.692 * r, 0.66 * r], '#57594a');
  }

  // Rear frame, oxidized tail lamps and a spare mounted off centre.
  block(parts, [0.91 * r, 0.074 * r, 0.062 * r], [0, 0.284 * r, 0.882 * r], '#42443a');
  for (const side of [-1, 1]) {
    block(parts, [0.111 * r, 0.064 * r, 0.036 * r], [side * 0.36 * r, 0.363 * r, 0.891 * r], '#353832');
    block(parts, [0.078 * r, 0.043 * r, 0.014 * r], [side * 0.36 * r, 0.362 * r, 0.916 * r], '#a15e46');
  }
  const spare = new TorusGeometry(0.119 * r, 0.046 * r, 5, 12);
  part(parts, spare.translate(-0.18 * r, 0.535 * r, 0.915 * r), '#292e2e');
  const spareHub = new CylinderGeometry(0.074 * r, 0.091 * r, 0.031 * r, 10).rotateX(Math.PI / 2);
  part(parts, spareHub.translate(-0.18 * r, 0.535 * r, 0.937 * r), '#817b69');
  const spareLock = new CylinderGeometry(0.030 * r, 0.030 * r, 0.014 * r, 6).rotateX(Math.PI / 2);
  part(parts, spareLock.translate(-0.18 * r, 0.535 * r, 0.957 * r), '#454941');

  block(parts, [0.44 * r, 0.146 * r, 0.026 * r], [0, 0.454 * r, -0.856 * r], '#262a2b');
  for (const x of [-0.17, -0.115, -0.057, 0, 0.057, 0.115, 0.17]) {
    block(parts, [0.018 * r, 0.119 * r, 0.01 * r], [x * r, 0.451 * r, -0.873 * r], '#7a7768');
  }
  block(parts, [0.96 * r, 0.063 * r, 0.065 * r], [0, 0.285 * r, -0.87 * r], '#34362f', 0.047);
  for (const piece of parts) piece.scale(0.96, 1, 0.96);
  return object(parts, 'Weathered disabled cargo truck', 0.84, 0.1);
}
