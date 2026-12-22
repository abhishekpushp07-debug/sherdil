import { Group, InstancedMesh, Matrix4, Mesh, MeshStandardMaterial } from 'three';
import { SOLID } from '../../core/data/enemies.ts';
import type { MissionDef, Vec } from '../../core/types.ts';
import { METRE } from './camera.ts';
import { granite } from './land-grain.ts';
import { makeRock } from './object-cover.ts';
import { block, object, type Parts } from './object-geometry.ts';
import { makeCover } from './objects.ts';

// Short survey stakes follow the actual rectangular movement limits. No collision of their own.
function boundary(width: number, depth: number): InstancedMesh {
  const parts: Parts = [];
  block(parts, [0.09, 0.74, 0.09], [0, 0.34, 0], '#614d39');
  block(parts, [0.095, 0.11, 0.095], [0, 0.56, 0], '#ee9138');
  block(parts, [0.095, 0.07, 0.095], [0, 0.66, 0], '#f8e8ca');
  const stake = object(parts, 'Survey stake');
  const nx = Math.ceil(width / 4), nz = Math.ceil(depth / 4);
  const posts = new InstancedMesh(stake.geometry, stake.material, 2 * (nx + nz));
  const transform = new Matrix4();
  let i = 0;
  for (let j = 0; j < nx; j++) {
    posts.setMatrixAt(i++, transform.makeTranslation(j * width / nx, 0, 0));
    posts.setMatrixAt(i++, transform.makeTranslation(width - j * width / nx, 0, depth));
  }
  for (let j = 0; j < nz; j++) {
    posts.setMatrixAt(i++, transform.makeTranslation(width, 0, j * depth / nz));
    posts.setMatrixAt(i++, transform.makeTranslation(0, 0, depth - j * depth / nz));
  }
  posts.name = 'Route boundary';
  posts.receiveShadow = true;
  return posts;
}

export function missionCover({ size, obstacles }: MissionDef) {
  const root = new Group();
  root.add(boundary(size.w / METRE, size.h / METRE));
  const solid: { mesh: Mesh; surface: MeshStandardMaterial; radius: number; height: number }[] = [];
  let stone: ReturnType<typeof granite> | undefined;
  obstacles.forEach(({ kind, pos, r }, i) => {
    const radius = r / METRE;
    const mesh = kind === 'rock' ? makeRock(radius, i + 1, stone ??= granite()) : makeCover(kind, radius, i + 1);
    mesh.position.set(pos.x / METRE, kind === 'rock' ? -0.025 : 0, pos.y / METRE);
    root.add(mesh);
    if (!SOLID[kind] || !(mesh instanceof Mesh) || !(mesh.material instanceof MeshStandardMaterial)) return;
    mesh.geometry.computeBoundingBox();
    solid.push({ mesh, surface: mesh.material, radius, height: mesh.geometry.boundingBox.max.y + mesh.position.y });
  });

  // Test the sightline to the boots, including the near side of each cover volume.
  function update(p: Vec, eye: { y: number; z: number }): void {
    const x = p.x / METRE, z = p.y / METRE;
    const slope = eye.y / (eye.z - z);
    for (const { mesh, surface, radius, height } of solid) {
      const dz = mesh.position.z - z;
      const blocks = dz > 0 && dz < eye.z - z && Math.abs(mesh.position.x - x) < radius + 0.36
        && height > Math.max(0, dz - radius) * slope;
      if (blocks === surface.transparent) continue;
      surface.transparent = blocks;
      surface.depthWrite = !blocks;
      surface.opacity = blocks ? 0.2 : 1;
      surface.needsUpdate = true;
    }
  }
  return { root, update };
}
