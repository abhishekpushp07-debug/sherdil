import { PlaneGeometry, type Mesh } from 'three';
import { SOLID } from '../../core/data/enemies.ts';
import type { Obstacle } from '../../core/types.ts';
import { METRE } from './camera.ts';
import { smooth } from './land-noise.ts';

// Half extents and corner radii follow the model bases in obstacle-radius units.
const bases: Partial<Record<Obstacle['kind'], {
  halfX: number; halfZ: number; corner: number; depth: number;
}>> = {
  rock: { halfX: 0.69, halfZ: 0.64, corner: 0.57, depth: 0.32 },
  post: { halfX: 0.62, halfZ: 0.55, corner: 0.11, depth: 0.36 },
  sandbag: { halfX: 0.91, halfZ: 0.27, corner: 0.22, depth: 0.28 },
  truck: { halfX: 0.48, halfZ: 0.83, corner: 0.20, depth: 0.30 },
};

export function bakeCoverContact(ground: Mesh, obstacles: readonly Obstacle[]): void {
  const { geometry } = ground;
  if (obstacles.length === 0 || !(geometry instanceof PlaneGeometry)) return;
  const color = geometry.getAttribute('color');
  if (!color) return;
  const vertices = geometry.getAttribute('position');
  const { width, height, widthSegments, heightSegments } = geometry.parameters;
  const columns = widthSegments + 1;
  const x0 = vertices.getX(0), z0 = vertices.getZ(0);
  const dx = width / widthSegments, dz = height / heightSegments;
  const occlusion = new Float32Array(color.count);

  for (const { kind, pos, r } of obstacles) {
    const base = bases[kind];
    if (!SOLID[kind] || !base) continue;
    const x = pos.x / METRE, z = pos.y / METRE, radius = r / METRE;
    const halfX = base.halfX * radius, halfZ = base.halfZ * radius;
    const round = base.corner * radius, fringe = 0.30 + 0.24 * radius;
    const left = Math.max(0, Math.ceil((x - halfX - fringe - x0) / dx));
    const right = Math.min(widthSegments, Math.floor((x + halfX + fringe - x0) / dx));
    const north = Math.max(0, Math.ceil((z - halfZ - fringe - z0) / dz));
    const south = Math.min(heightSegments, Math.floor((z + halfZ + fringe - z0) / dz));
    for (let row = north; row <= south; row++) {
      const v = Math.max(0, Math.abs(z0 + row * dz - z) - halfZ + round);
      for (let col = left; col <= right; col++) {
        const u = Math.max(0, Math.abs(x0 + col * dx - x) - halfX + round);
        const distance = Math.max(0, Math.hypot(u, v) - round);
        const shade = base.depth * (1 - smooth(distance / fringe));
        const i = row * columns + col;
        occlusion[i] = Math.max(occlusion[i]!, shade);
      }
    }
  }
  for (let i = 0; i < color.count; i++) {
    const shade = occlusion[i]!;
    if (shade === 0) continue;
    const light = 1 - shade;
    // Preserve snow hue so footTracks still recognises shaded snow.
    color.setXYZ(i, color.getX(i) * light, color.getY(i) * light, color.getZ(i) * light);
  }
  color.needsUpdate = true;
}
