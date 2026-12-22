import { Box3, Group, MathUtils, PlaneGeometry, Ray, Vector3, type BufferGeometry } from 'three';
import type { Objective, World } from '../../core/types.ts';
import { METRE } from './camera.ts';
import { inSight } from './cast.ts';
import { instances } from './effect-pool.ts';
import { block, grain, object, part, type Paint, type Parts } from './object-geometry.ts';

type Delivery = Extract<Objective, { kind: 'deliver' }>;
const BOOT_OFFSETS = [-0.22, 0, 0.22];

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

function supplyBatches(model: ReturnType<typeof object>, count: number) {
  const solid = instances(model.name, model.geometry, model.material, count);
  const material = model.material.clone();
  material.transparent = true;
  material.opacity = 0.17;
  material.depthWrite = false;
  const faded = instances(model.name + ' (faded)', model.geometry, material, count);
  solid.mesh.receiveShadow = faded.mesh.receiveShadow = true;
  return { solid, faded };
}

function cacheBounds(geometry: BufferGeometry): Box3 {
  // The pallet slats sit below the boots. Only the covered stack can hide them.
  const bounds = new Box3(), point = new Vector3();
  const positions = geometry.getAttribute('position');
  for (let i = 0; i < positions.count; i++) {
    point.fromBufferAttribute(positions, i);
    if (point.y > 0.15) bounds.expandByPoint(point);
  }
  bounds.min.y = 0.13;
  return bounds;
}

function bootOcclusion() {
  const ray = new Ray(), foot = new Vector3(), hit = new Vector3();
  return (world: World, eye: Vector3, bounds: Box3, x: number, y: number, z: number, sine: number, cosine: number): boolean => {
    const ex = eye.x - x, ez = eye.z - z;
    ray.origin.set(ex * cosine - ez * sine, eye.y - y, ex * sine + ez * cosine);
    if (bounds.containsPoint(ray.origin)) return true;
    const pz = world.p.pos.y / METRE - z;
    const px = world.p.pos.x / METRE - x;
    for (const offset of BOOT_OFFSETS) {
      const dx = px + offset;
      foot.set(dx * cosine - pz * sine, 0.09 - y, dx * sine + pz * cosine);
      ray.direction.subVectors(foot, ray.origin);
      const distance = ray.direction.length();
      if (distance <= 0) continue;
      ray.direction.divideScalar(distance);
      if (ray.intersectBox(bounds, hit) && hit.distanceToSquared(ray.origin) < distance * distance) return true;
    }
    return false;
  };
}

export function supplyView(objective: Delivery) {
  const root = new Group();
  root.name = 'Supply stops';
  const stations = objective.stops.map((stop, index) => {
    const side = index % 2 === 0 ? 1 : -1;
    const yaw = side * 0.11;
    return { x: stop.x + side * 47, y: stop.y - 31, yaw, sine: Math.sin(yaw), cosine: Math.cos(yaw) };
  });
  const building = cache();
  const goods = load();
  const shelterBounds = cacheBounds(building.geometry);
  goods.geometry.computeBoundingBox();
  const loadBounds = goods.geometry.boundingBox!;
  const shelters = supplyBatches(building, stations.length);
  const loads = supplyBatches(goods, stations.length);
  const batches = [shelters.solid, loads.solid, shelters.faded, loads.faded];
  root.add(...batches.map(batch => batch.mesh));
  const blocksBoots = bootOcclusion();

  function update(world: World, sight: number, eye?: Vector3): void {
    for (const batch of batches) batch.reset();
    const { step, hold } = world.goal;
    for (const [index, station] of stations.entries()) {
      if (!inSight(world, station, sight)) continue;
      const x = station.x / METRE, z = station.y / METRE;
      const { yaw, sine, cosine } = station;
      const shelter = eye && blocksBoots(world, eye, shelterBounds, x, 0, z, sine, cosine) ? shelters.faded : shelters.solid;
      shelter.put(x, 0, z, 1, 1, 1, 0xffffff, yaw);
      if (index > step) continue;
      const progress = index < step ? 1 : MathUtils.smoothstep(hold / objective.holdSeconds, 0, 1);
      const along = MathUtils.lerp(1.02, 0.045, progress);
      const cargoX = x + sine * along, cargoY = 0.127, cargoZ = z + cosine * along;
      const cargo = eye && blocksBoots(world, eye, loadBounds, cargoX, cargoY, cargoZ, sine, cosine) ? loads.faded : loads.solid;
      cargo.put(cargoX, cargoY, cargoZ, 1, 1, 1, 0xffffff, yaw);
    }
    for (const batch of batches) batch.commit();
  }

  return { root, update };
}
