import assert from 'node:assert/strict';
import test from 'node:test';
import { groundKey } from '../../src/render/cache.ts';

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
