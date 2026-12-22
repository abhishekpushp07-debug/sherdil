import { Color, DynamicDrawUsage, InstancedMesh, Object3D, RingGeometry } from 'three';
import type { BufferGeometry, ColorRepresentation, Material } from 'three';
import { vision } from '../../core/combat.ts';
import type { Vec, World } from '../../core/types.ts';

export const METRES = 1 / 20;
export type Sight = { pos: Vec; radiusSquared: number };

export function effectSight(world: World): Sight {
  const radius = Math.min(2200, vision(world));
  return { pos: world.p.pos, radiusSquared: radius * radius };
}

export function seen({ pos, radiusSquared }: Sight, x: number, z: number): boolean {
  return (x - pos.x) ** 2 + (z - pos.y) ** 2 <= radiusSquared;
}

export function flatRing(inner: number, segments = 48): RingGeometry {
  return new RingGeometry(inner, 1, segments).rotateX(-Math.PI / 2);
}

export function instances(name: string, geometry: BufferGeometry, material: Material, capacity: number) {
  const mesh = new InstancedMesh(geometry, material, capacity);
  mesh.name = name;
  mesh.frustumCulled = false;
  mesh.instanceMatrix.setUsage(DynamicDrawUsage);
  const transform = new Object3D();
  const color = new Color();
  mesh.setColorAt(0, color);
  mesh.instanceColor?.setUsage(DynamicDrawUsage);
  mesh.count = 0;

  return {
    mesh,
    reset(): void { mesh.count = 0; },
    put(x: number, y: number, z: number, sx: number, sy: number, sz: number, tint: ColorRepresentation, yaw = 0, pitch = 0): void {
      if (mesh.count === capacity) return;
      transform.position.set(x, y, z);
      transform.scale.set(sx, sy, sz);
      transform.rotation.set(pitch, yaw, 0, 'YXZ');
      transform.updateMatrix();
      const index = mesh.count++;
      mesh.setMatrixAt(index, transform.matrix);
      mesh.setColorAt(index, color.set(tint));
    },
    commit(): void {
      if (!mesh.count) return;
      mesh.instanceMatrix.clearUpdateRanges();
      mesh.instanceMatrix.addUpdateRange(0, mesh.count * 16);
      mesh.instanceMatrix.needsUpdate = true;
      if (mesh.instanceColor) {
        mesh.instanceColor.clearUpdateRanges();
        mesh.instanceColor.addUpdateRange(0, mesh.count * 3);
        mesh.instanceColor.needsUpdate = true;
      }
    },
  };
}

export function visibleLine(
  pool: ReturnType<typeof instances>, sight: Sight,
  ax: number, az: number, bx: number, bz: number,
  height: number, width: number, tint: ColorRepresentation,
): void {
  const dx = bx - ax;
  const dz = bz - az;
  const lengthSquared = dx * dx + dz * dz;
  if (!lengthSquared) return;
  const sx = ax - sight.pos.x;
  const sz = az - sight.pos.y;
  const closest = -(sx * dx + sz * dz) / lengthSquared;
  const halfSquared = (sight.radiusSquared - (sx + closest * dx) ** 2 - (sz + closest * dz) ** 2) / lengthSquared;
  if (halfSquared <= 0) return;
  const half = Math.sqrt(halfSquared);
  const start = Math.max(0, closest - half);
  const end = Math.min(1, closest + half);
  if (end <= start) return;
  const mid = (start + end) / 2;
  pool.put((ax + dx * mid) * METRES, height, (az + dz * mid) * METRES,
    width, width * 0.45, Math.sqrt(lengthSquared) * (end - start) * METRES, tint, Math.atan2(dx, dz));
}
