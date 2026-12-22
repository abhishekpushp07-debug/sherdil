import { Group, MathUtils, PlaneGeometry } from 'three';
import type { Objective, World } from '../../core/types.ts';
import { METRE } from './camera.ts';
import { inSight } from './cast.ts';
import { instances } from './effect-pool.ts';
import { block, grain, object, part, type Paint, type Parts } from './object-geometry.ts';

type Delivery = Extract<Objective, { kind: 'deliver' }>;

const timber = (tint: string, seed: number): Paint => (out, x, y, z, up) => {
  const worn = grain(x * 2, y * 2, z * 7, seed);
  out.set(tint).multiplyScalar(0.76 + worn * 0.25 + Math.max(0, up) * 0.12);
};

function crate(parts: Parts, x: number, floor: number, z: number, w: number, h: number, d: number, seed: number): void {
  block(parts, [w, h, d], [x, floor + h / 2, z], timber('#795d40', seed));
  for (let i = 0; i < 3; i++) {
    const atZ = z + d * ((i + 0.5) / 3 - 0.5);
    block(parts, [w, 0.033, d / 3 - 0.009], [x, floor + h, atZ], timber('#8a6d50', seed + i));
    const atY = floor + h * (i + 0.5) / 3;
    block(parts, [w, h / 3 - 0.007, 0.028], [x, atY, z + d / 2], timber('#947654', seed + 3 + i));
  }
  for (const side of [-1, 1]) {
    const atX = x + side * (w / 2 - 0.049);
    block(parts, [0.083, h + 0.032, 0.046], [atX, floor + h / 2, z + d / 2 + 0.02], timber('#614a32', seed + side));
    block(parts, [0.084, 0.042, d + 0.028], [atX, floor + h + 0.024, z], '#6e553e');
  }
  block(parts, [0.21, 0.036, 0.034], [x, floor + h * 0.76, z + d / 2 + 0.022], '#45443e');
}

function cache() {
  const parts: Parts = [];
  for (const side of [-1, 1]) {
    block(parts, [0.14, 0.12, 2.62], [side * 0.37, 0.04, 0.2], timber('#5a4a38', side));
  }
  for (const z of [-0.99, -0.69, -0.39, 0.02, 0.6, 1.17]) {
    block(parts, [1.89, 0.065, 0.19], [0, 0.094, z], timber('#6f5b42', z));
  }
  crate(parts, -0.48, 0.13, -0.76, 0.78, 0.44, 0.68, 3);
  crate(parts, 0.38, 0.13, -0.73, 0.77, 0.52, 0.67, 4);

  const canvas = new PlaneGeometry(1.92, 1.18, 8, 6).rotateX(-Math.PI / 2);
  const points = canvas.getAttribute('position');
  for (let i = 0; i < points.count; i++) {
    const x = points.getX(i), z = points.getZ(i);
    const slope = 0.13 * (x / 0.96) ** 2 + 0.32 * (z / 0.59) ** 8;
    const folds = 0.026 * Math.sin(x * 22 + z * 4) * Math.abs(z / 0.59);
    points.setXYZ(i, x, 0.77 - slope + folds, z - 0.76);
  }
  canvas.computeVertexNormals();
  part(parts, canvas, (out, x, y, z, up) => {
    out.set('#827d62').multiplyScalar(0.72 + 0.21 * grain(x, y, z, 7) + 0.23 * Math.max(0, up));
  });
  return object(parts, 'Supply cache shelters');
}

function load() {
  const parts: Parts = [];
  for (const x of [-0.32, 0.32]) block(parts, [0.13, 0.048, 0.76], [x, 0.024, 0], '#594e3d');
  crate(parts, 0, 0.046, 0, 0.86, 0.43, 0.59, 10);
  block(parts, [0.63, 0.20, 0.48], [0.04, 0.593, 0.018], timber('#aaa07c', 11), -0.065);
  for (const x of [-0.14, 0.21]) {
    block(parts, [0.046, 0.020, 0.51], [x, 0.693, 0.016], '#494c3a');
    block(parts, [0.048, 0.22, 0.022], [x, 0.589, 0.269], '#494c3a');
    block(parts, [0.073, 0.039, 0.024], [x, 0.617, 0.287], '#706653');
  }
  return object(parts, 'Supply delivery loads');
}

export function supplyView(objective: Delivery) {
  const root = new Group();
  root.name = 'Supply stops';
  const stations = objective.stops.map((stop, index) => {
    const side = index % 2 === 0 ? 1 : -1;
    return { x: stop.x + side * 47, y: stop.y - 31, yaw: side * 0.11 };
  });
  const building = cache();
  const goods = load();
  const shelters = instances(building.name, building.geometry, building.material, stations.length);
  const loads = instances(goods.name, goods.geometry, goods.material, stations.length);
  shelters.mesh.receiveShadow = loads.mesh.receiveShadow = true;
  root.add(shelters.mesh, loads.mesh);

  function update(world: World, sight: number): void {
    shelters.reset();
    loads.reset();
    const { step, hold } = world.goal;
    for (const [index, station] of stations.entries()) {
      if (!inSight(world, station, sight)) continue;
      const x = station.x / METRE, z = station.y / METRE;
      shelters.put(x, 0, z, 1, 1, 1, 0xffffff, station.yaw);
      if (index > step) continue;
      const progress = index < step ? 1 : MathUtils.smoothstep(hold / objective.holdSeconds, 0, 1);
      const along = MathUtils.lerp(1.02, 0.045, progress);
      loads.put(x + Math.sin(station.yaw) * along, 0.127, z + Math.cos(station.yaw) * along,
        1, 1, 1, 0xffffff, station.yaw);
    }
    shelters.commit();
    loads.commit();
  }

  return { root, update };
}
