import { BoxGeometry, BufferAttribute, Color, CylinderGeometry, ExtrudeGeometry, Shape } from 'three';
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js';
import { bag } from './object-cover.ts';
import { addArtilleryCrew } from './artillery-crew.ts';
import { block, grain, link, object, part, type Paint, type Parts } from './object-geometry.ts';

const CONCRETE = new Color('#686c66');
const AGGREGATE = new Color('#999483');
const SNOW = new Color('#e0e8ed');
const GREEN_STEEL = new Color('#555f52');
const OXIDE = new Color('#866451');
export const DRONE_HULL_Y = 1.9;

export function makeBunker() {
  const parts: Parts = [];
  const stone: Paint = (color, x, y, z, up) => {
    const n = grain(x, y, z, 11);
    color.copy(CONCRETE).lerp(AGGREGATE, 0.16 + 0.41 * n);
    if (y > 0.82 && up > 0.4) color.lerp(SNOW, 0.08 + 0.45 * n + 0.12 * Math.sin(3 * x + 7 * z));
  };
  const foundation = new CylinderGeometry(1.22, 1.42, 0.56, 8, 4).rotateY(Math.PI / 8);
  part(parts, foundation.translate(0, 0.28, 0), stone);
  const slab = new CylinderGeometry(0.99, 1.26, 0.28, 8, 3).rotateY(Math.PI / 8);
  part(parts, slab.translate(0, 0.86, 0), stone);

  block(parts, [1.52, 0.21, 1.00], [0, 0.635, 0.38], stone);
  for (const side of [-1, 1]) {
    block(parts, [0.37, 0.29, 1.40], [side * 0.819, 0.642, -0.10], stone, side * 0.13);
    const buttress = new BoxGeometry(0.34, 0.56, 0.49, 2, 3, 2).rotateX(-0.27);
    part(parts, buttress.rotateY(side * 0.18).translate(side * 0.69, 0.338, -0.88), stone);
  }
  block(parts, [1.26, 0.17, 0.07], [0, 0.638, -0.73], '#292c28');
  block(parts, [1.11, 0.085, 0.25], [0, 0.572, -1.03], '#696f6a');
  for (const side of [-1, 1]) {
    block(parts, [0.23, 0.042, 0.05], [side * 0.61, 0.378, -1.17], '#5c6058', side * 0.16);
    block(parts, [0.23, 0.036, 0.052], [side * 0.79, 0.214, -1.05], '#777b71', side * 0.34);
  }
  // Stagger the hessian seams. Keep the silhouette inside the same 1.5 m
  // collision footprint apart from the barrel that indicates the firing arc.
  for (let course = 0; course < 2; course++) {
    const radius = course ? 1.238 : 1.265;
    for (let i = 0; i < 12; i++) {
      const angle = (i + course * .5) * Math.PI / 6;
      bag(parts, 1, Math.sin(angle) * radius, .137 + .225 * course, Math.cos(angle) * radius,
        angle, 13 * course + i, true);
    }
  }
  link(parts, [0,.652,-.83], [0,.652,-1.88], .053, '#343733', 10);
  link(parts, [0,.652,-1.16], [0,.652,-1.48], .079, '#43453e', 10);
  link(parts, [0,.652,-1.81], [0,.652,-1.96], .072, '#212628', 10);
  return object(parts, 'Low concrete bunker', 0.91);
}

export function makeArtillery() {
  const parts: Parts = [];
  const steel: Paint = (color, x, y, z, up) => {
    const n = grain(x, y, z, 29);
    color.copy(GREEN_STEEL).lerp(OXIDE, 0.17 + 0.27 * n);
    if (up > 0.8) color.lerp(SNOW, 0.15 + 0.24 * n);
  };
  block(parts, [0.86, 0.20, 0.65], [0, 0.32, 0.15], steel);
  block(parts, [0.55, 0.30, 0.44], [0, 0.52, 0.04], steel);
  for (const side of [-1, 1]) {
    const wheel = new CylinderGeometry(0.325, 0.325, 0.13, 18).rotateZ(Math.PI / 2);
    part(parts, wheel.translate(side * 0.47, 0.325, 0.17), '#272b2a');
    const hub = new CylinderGeometry(0.205, 0.205, 0.032, 12).rotateZ(Math.PI / 2);
    part(parts, hub.translate(side * 0.536, 0.325, 0.17), steel);
    link(parts, [side * 0.33, 0.32, 0.35], [side * 0.56, 0.06, 0.84], 0.053, steel);
  }
  const outline = new Shape().moveTo(-0.445, -0.235).lineTo(0.445, -0.235).lineTo(0.462, 0.105)
    .lineTo(0.322, 0.234).lineTo(-0.322, 0.234).lineTo(-0.462, 0.105).closePath();
  const shield = new ExtrudeGeometry(outline, { depth: 0.062, bevelSize: 0.013, bevelThickness: 0.010, bevelSegments: 1 });
  shield.translate(0, 0, -0.031).rotateX(-0.20);
  part(parts, shield.translate(0, 0.65, -0.34), steel);
  for (const x of [-0.37, 0.37]) {
    link(parts, [x, 0.70, -0.386], [x, 0.701, -0.402], 0.019, '#828571');
    link(parts, [x, 0.50, -0.357], [x, 0.504, -0.37], 0.019, '#828571');
  }
  link(parts, [0, 0.735, 0.16], [0, 0.81, -0.52], 0.111, steel, 12);
  // The sleeve and both crew stay fixed. Only the tube and muzzle travel
  // along the bore, occupying a single span in the merged position buffer.
  const components = () => parts.reduce((n, part) => n + part.getAttribute('position').count * 3, 0);
  const start = components();
  link(parts, [0, 0.80, -0.51], [0, 0.90, -1.18], 0.073, steel, 12);
  link(parts, [0, 0.885, -1.10], [0, 0.90, -1.20], 0.094, '#4f5650', 12);
  link(parts, [0, 0.90, -1.20], [0, 0.899, -1.204], 0.057, '#222929', 12);
  const end = components();
  addArtilleryCrew(parts);
  const gun = object(parts, 'Low field artillery carriage', 0.70, 0.24);
  const position = gun.geometry.getAttribute('position');
  let rest: Float32Array | undefined;
  let prior = 0;
  function recoil(amount: number) {
    if (amount === prior || !(position instanceof BufferAttribute)) return;
    prior = amount;
    const data = position.array;
    rest ??= new Float32Array(data.subarray(start, end));
    const travel = .18 * amount;
    for (let i = 0; i < rest.length; i += 3) {
      data[start+i+1] = rest[i+1]! - travel * .10 / .67;
      data[start+i+2] = rest[i+2]! + travel;
    }
    position.clearUpdateRanges();
    position.addUpdateRange(start, end - start);
    position.needsUpdate = true;
  }
  return Object.assign(gun, { recoil });
}

export function makeDrone() {
  const parts: Parts = [];
  const center = DRONE_HULL_Y;
  const hull = new RoundedBoxGeometry(0.37, 0.18, 0.50, 2, 0.06);
  part(parts, hull.translate(0, center, 0.005), '#647073');
  block(parts, [0.27, 0.064, 0.38], [0, center - 0.087, 0.015], '#363f42');
  for (const z of [0.043, 0.073, 0.103]) block(parts, [0.131, 0.009, 0.012], [0, center + 0.09, z], '#4d5b60');
  for (const side of [-1, 1]) {
    for (const forward of [-1, 1]) {
      const x = side * 0.36;
      const z = forward * 0.29;
      link(parts, [side * 0.11, center - 0.005, forward * 0.10], [x, center + 0.015, z], 0.026, '#4d5759');
      part(parts, new CylinderGeometry(0.047, 0.046, 0.065, 10).translate(x, center + 0.023, z), '#313a3d');
      part(parts, new CylinderGeometry(0.025, 0.026, 0.037, 8).translate(x, center + 0.068, z), '#262e30');
      block(parts, [0.254, 0.014, 0.036], [x, center + 0.071, z], '#4b5457', side * forward * 0.56);
    }
    block(parts, [0.029, 0.023, 0.024], [side * 0.13, center - 0.015, -0.236], '#9aa89a');
  }
  block(parts, [0.13, 0.065, 0.066], [0, center - 0.10, -0.185], '#42494b');
  link(parts, [0, center - 0.102, -0.212], [0, center - 0.102, -0.234], 0.036, '#222b2e', 12);
  link(parts, [0, center - 0.102, -0.234], [0, center - 0.102, -0.239], 0.024, '#4e6a77', 12);
  return object(parts, 'Recon quadrotor', 0.63, 0.23);
}
