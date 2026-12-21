import { BoxGeometry, Color, CylinderGeometry } from 'three';
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js';
import { block, grain, object, part, type Paint, type Parts } from './object-geometry.ts';

const TIMBER = new Color('#624936');
const ENDGRAIN = new Color('#a18159');
const FROST = new Color('#dbe4e9');
const STEEL = new Color('#52584a');
const RUST = new Color('#7a5039');

export function makePost(radius: number, seed: number) {
  const r = radius;
  const parts: Parts = [];
  const wood: Paint = (color, x, y, z, up) => {
    const n = grain(x, y, z, seed);
    const streak = 0.5 + Math.sin(76 * (x + z) / r + 2 * y / r) * 0.5;
    color.copy(TIMBER).lerp(ENDGRAIN, 0.17 + n * 0.2 + streak * 0.25);
    if (up > 0.5) color.lerp(FROST, 0.24 + 0.50 * n);
  };
  for (const [x, z] of [[-0.61, -0.53], [0.61, -0.53], [-0.61, 0.53], [0.61, 0.53]] as const) {
    const tall = x < 0 || z > 0 ? 0.89 : 0.51;
    const post = new BoxGeometry(0.115 * r, tall * r, 0.12 * r, 1, 5, 1);
    part(parts, post.translate(x * r, tall * r / 2, z * r), wood);
  }

  // Missing boards at the front reveal the interior floor and opposite wall.
  for (let i = 0; i < 6; i++) {
    const x = (-0.47 + i * 0.188) * r;
    block(parts, [0.177 * r, 0.09 * r, 1.13 * r], [x, 0.05 * r, 0], wood);
    const h = (0.58 + grain(x, 2, 0, seed) * 0.17) * r;
    part(parts, new BoxGeometry(0.177 * r, h, 0.062 * r, 2, 6, 1).translate(x, h / 2, 0.52 * r), wood);
  }
  for (const side of [-1, 1]) {
    for (let i = 0; i < 5; i++) {
      const z = (-0.39 + 0.2 * i) * r;
      const tall = side < 0 ? 0.66 + 0.13 * grain(i, 0, side, seed) : 0.22 + 0.09 * i;
      const board = new BoxGeometry(0.06 * r, tall * r, 0.185 * r, 1, 6, 2);
      part(parts, board.rotateX((i % 3 - 1) * 0.032).translate(side * 0.59 * r, tall * r / 2, z), wood);
    }
  }

  for (let i = 0; i < 4; i++) {
    const beam = new BoxGeometry(0.18 * r, 0.06 * r, 0.90 * r, 2, 1, 9);
    part(parts, beam.rotateX(0.15).translate((-0.53 + 0.181 * i) * r, 0.89 * r, 0.13 * r), wood);
  }
  block(parts, [1.22 * r, 0.075 * r, 0.12 * r], [0, 0.846 * r, 0.53 * r], wood);
  block(parts, [0.79 * r, 0.065 * r, 0.09 * r], [-0.17 * r, 0.915 * r, -0.30 * r], wood);
  for (const y of [0.24, 0.49]) {
    block(parts, [1.14 * r, 0.054 * r, 0.054 * r], [0, y * r, 0.474 * r], '#765d47');
    block(parts, [0.059 * r, 0.053 * r, 0.99 * r], [-0.546 * r, y * r, 0], '#765d47');
  }
  return object(parts, 'Damaged timber guard post');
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
  for (const side of [-1, 1]) {
    block(parts, [0.055 * r, 0.20 * r, 0.84 * r], [side * 0.433 * r, 0.51 * r, 0.45 * r], weathered);
    block(parts, [0.024 * r, 0.151 * r, 0.232 * r], [side * 0.424 * r, 0.749 * r, -0.207 * r], '#35454a');
    block(parts, [0.028 * r, 0.022 * r, 0.064 * r], [side * 0.438 * r, 0.597 * r, -0.14 * r], '#8b8070');
    const glass = new BoxGeometry(0.309 * r, 0.138 * r, 0.018 * r).rotateX(0.153);
    part(parts, glass.translate(side * 0.172 * r, 0.76 * r, -0.430 * r), '#34464a');
    const lamp = new CylinderGeometry(0.056 * r, 0.056 * r, 0.027 * r, 12).rotateX(Math.PI / 2);
    part(parts, lamp.translate(side * 0.334 * r, 0.481 * r, -0.853 * r), side > 0 ? '#b5b2a0' : '#444643');
  }
  const hatch = new BoxGeometry(0.84 * r, 0.19 * r, 0.035 * r).rotateX(-0.23);
  part(parts, hatch.translate(0, 0.48 * r, 0.875 * r), weathered);
  block(parts, [0.44 * r, 0.146 * r, 0.026 * r], [0, 0.454 * r, -0.856 * r], '#262a2b');
  for (const x of [-0.17, -0.115, -0.057, 0, 0.057, 0.115, 0.17]) {
    block(parts, [0.018 * r, 0.119 * r, 0.01 * r], [x * r, 0.451 * r, -0.873 * r], '#7a7768');
  }
  block(parts, [0.96 * r, 0.063 * r, 0.065 * r], [0, 0.285 * r, -0.87 * r], '#34362f', 0.047);
  for (const piece of parts) piece.scale(0.96, 1, 0.96);
  return object(parts, 'Weathered disabled cargo truck', 0.84, 0.1);
}
