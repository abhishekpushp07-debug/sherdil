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
  // Each bough samples just one half-height spray, while the bark uses the full strip.
  const panels = new Set<string>();
  for (let i = 0; i < index.count; i += 3) {
    const a = index.getX(i), b = index.getX(i + 1), c = index.getX(i + 2);
    const x = (uv.getX(a) + uv.getX(b) + uv.getX(c)) * map.image.width / 3;
    if (x < 16) {
      panels.add('bark');
      continue;
    }
    const y = [uv.getY(a), uv.getY(b), uv.getY(c)];
    assert.ok(Math.max(...y) < .5 || Math.min(...y) > .5);
    panels.add((x < 136 ? 'sheltered' : 'exposed') + (y[0]! < .5 ? '-low' : '-high'));
  }
  assert.equal(panels.size, 5);
  assert.equal(trees.castShadow, false);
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
