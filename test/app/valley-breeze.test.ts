import assert from 'node:assert/strict';
import test from 'node:test';
import { InstancedMesh } from 'three';
import { makeLandscape } from '../../src/render/valley/landscape.ts';
import { release } from '../../src/render/valley/release.ts';

test('pines: wind seeks by time and leaves the instance buffer unchanged in storms', () => {
  const land = makeLandscape(28, 36);
  const trees = land.getObjectByName('Valley pines');
  assert.ok(trees instanceof InstancedMesh);
  const version = trees.instanceMatrix.version;
  const poses = trees.instanceMatrix.array.slice();
  const initial = land.breeze(0, false);
  const a = initial.clone();
  const b = land.breeze(1, false).clone();
  assert.notDeepEqual(a, b);
  assert.deepEqual(land.breeze(0, false), a);
  assert.ok(land.breeze(1, true).y > b.y);
  assert.equal(land.breeze(1, true), initial);
  assert.deepEqual(land.breeze(1, false), b);
  assert.equal(trees.instanceMatrix.version, version);
  assert.deepEqual(trees.instanceMatrix.array, poses);
  release(land);
});
