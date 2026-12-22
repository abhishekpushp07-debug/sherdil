import assert from 'node:assert/strict';
import test from 'node:test';
import { groundKey, visible } from '../../src/render/cache.ts';

test('ground cell: moving inside a cell keeps the same key', () => {
  const key = groundKey(0, 0, 1, 1);
  assert.equal(groundKey(255.99, 255.99, 1, 1), key);
  assert.notEqual(groundKey(256, 0, 1, 1), key);
  assert.notEqual(groundKey(0, 256, 1, 1), key);
  assert.notEqual(groundKey(0, 0, 1.25, 1), key);
  assert.notEqual(groundKey(0, 0, 1, 2), key);
  assert.notEqual(groundKey(-.001, 0, 1, 1), key);
  assert.equal(groundKey(-.001, -256, 1, 1), groundKey(-256, -.001, 1, 1));
  assert.notEqual(groundKey(-.001, -256, 1, 1), groundKey(-.001, -256.001, 1, 1));
});

test('visible: a circle touching the edge counts as seen', () => {
  const cam = { x: -100, y: 200 }, view = { w: 300, h: 400 }, radius = 12;
  for (const touching of [
    { x: -152, y: 400 }, { x: 252, y: 400 }, { x: 50, y: 148 }, { x: 50, y: 652 },
  ]) assert.equal(visible(touching, radius, cam, view), true);
  for (const offscreen of [
    { x: -153, y: 400 }, { x: 253, y: 400 }, { x: 50, y: 147 }, { x: 50, y: 653 },
  ]) assert.equal(visible(offscreen, radius, cam, view), false);
  assert.equal(visible({ x: -145, y: 400 }, 0, cam, view), false);
  assert.equal(visible({ x: -145, y: 400 }, 8, cam, view), true);
});
