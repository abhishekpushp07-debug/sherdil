import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Box3, SkinnedMesh, Vector3 } from 'three';
import { makeSoldier } from '../../src/render/valley/soldier.ts';

test('soldier: human scale, grounded soles and mirrored articulated limbs', () => {
  const { root } = makeSoldier('hero');
  root.updateMatrixWorld(true);
  const bounds = new Box3().setFromObject(root, true);
  assert.ok(Math.abs(bounds.min.y) < 0.001);
  assert.ok(Math.abs(bounds.max.y - 1.82) < 0.035);
  const mesh = root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  for (const joint of ['thigh', 'shin', 'foot', 'upperArm', 'forearm']) {
    const left = root.getObjectByName('left.' + joint)!;
    const right = root.getObjectByName('right.' + joint)!;
    assert.equal(left.position.x, -right.position.x || 0);
    assert.equal(left.position.y, right.position.y);
    assert.ok(mesh.skeleton.bones.includes(left as typeof mesh.skeleton.bones[number]));
  }
  assert.equal(root.getObjectByName('right.shin')?.parent?.name, 'right.thigh');
  assert.equal(root.getObjectByName('left.forearm')?.parent?.name, 'left.upperArm');
  const head = root.getObjectByName('head')!.getWorldPosition(new Vector3());
  assert.ok(head.y > 1.49 && head.y < 1.56);
});

test('soldier: continuous fitted field gear and generated fabric need just one draw mesh', () => {
  const { root } = makeSoldier('hero');
  const mesh = root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh && !Array.isArray(mesh.material));
  assert.ok(mesh.material.map.image.width >= 128);
  const bounds = new Box3().setFromObject(root, true);
  assert.ok(bounds.max.z > 0.32 && bounds.max.z < 0.52);
  assert.ok(bounds.max.y > 1.80 && bounds.max.y < 1.87);
  let calls = 0;
  root.traverse(node => { if (node instanceof SkinnedMesh) calls++; });
  assert.equal(calls, 1);
  for (const key of ['position', 'normal', 'uv', 'color']) {
    assert.ok(mesh.geometry.getAttribute(key).array.every(Number.isFinite));
  }
});
