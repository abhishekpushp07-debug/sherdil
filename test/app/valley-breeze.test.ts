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

test('pines: mixed crowns and snow sprays share the original tree budget', () => {
  const land = makeLandscape(70, 90);
  const trees = land.getObjectByName('Valley pines');
  assert.ok(trees instanceof InstancedMesh && !Array.isArray(trees.material));
  const { index, attributes } = trees.geometry;
  assert.ok(index && index.count <= 168 * 3);
  assert.ok(attributes.position.count <= 324);
  const map = trees.material.map;
  assert.deepEqual([map.image.width, map.image.height], [256, 128]);
  const { uv } = attributes;
  // The bark and the two branch patterns occupy separate atlas columns.
  const panels = new Set<string>();
  for (let i = 0; i < uv.count; i++) {
    const x = uv.getX(i) * map.image.width;
    panels.add(x < 16 ? 'bark' : x < 136 ? 'green' : 'snow');
  }
  assert.equal(panels.size, 3);
  const m = trees.instanceMatrix.array;
  let irregular = 0;
  for (let i = 0; i < m.length; i += 16) {
    const width = Math.hypot(m[i]!, m[i + 1]!, m[i + 2]!);
    const depth = Math.hypot(m[i + 8]!, m[i + 9]!, m[i + 10]!);
    if (Math.abs(width / depth - 1) > .1) irregular++;
  }
  assert.ok(irregular > trees.count / 3);
  release(land);
});
