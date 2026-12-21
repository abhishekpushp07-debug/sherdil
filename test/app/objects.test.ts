import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Box3, Mesh, MeshStandardMaterial, type Object3D } from 'three';
import { makeCover } from '../../src/render/valley/objects.ts';

function meshes(model: Object3D): Mesh[] {
  const found: Mesh[] = [];
  model.traverse((child) => { if (child instanceof Mesh) found.push(child); });
  return found;
}

function coverBounds(model: Object3D, radius: number): Box3 {
  const box = new Box3().setFromObject(model);
  const parts = meshes(model);
  assert.ok(parts.length > 0 && parts.length <= 2, 'cover draw call budget');
  let extent = 0;
  for (const part of parts) {
    assert.ok(part.material instanceof MeshStandardMaterial);
    assert.ok(part.receiveShadow);
    const vertices = part.geometry.getAttribute('position');
    for (let i = 0; i < vertices.count; i++) extent = Math.max(extent, Math.hypot(vertices.getX(i), vertices.getZ(i)));
  }
  assert.ok(extent >= radius * 0.72 && extent <= radius * 1.02, `footprint ${extent} at radius ${radius}`);
  assert.ok(Math.abs(box.min.y) < 0.08, `ground contact ${box.min.y}`);
  return box;
}

test('cover boulders and sandbags match the obstacle radius and sit on the ground', () => {
  for (const [kind, radius] of [['rock', 2.3], ['sandbag', 1.1]] as const) {
    const first = makeCover(kind, radius, 47);
    const same = makeCover(kind, radius, 47);
    const changed = makeCover(kind, radius, 61);
    assert.ok(coverBounds(first, radius).max.y > 0.6);
    const values = (model: Object3D) => meshes(model)[0]?.geometry.getAttribute('position').array;
    assert.deepEqual(values(first), values(same));
    assert.notDeepEqual(values(first), values(changed));
  }
});
