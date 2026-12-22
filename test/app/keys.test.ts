import assert from 'node:assert/strict';
import { test } from 'node:test';
import { keyVector } from '../../src/app/keys.ts';

test('keys: arrows and WASD give a vector', () => {
  assert.deepEqual(keyVector(new Set(['ArrowRight'])), { x: 1, y: 0 });
  assert.deepEqual(keyVector(new Set(['D'])), { x: 1, y: 0 });
  assert.deepEqual(keyVector(new Set(['W'])), { x: 0, y: -1 });
  const diagonal = keyVector(new Set(['ArrowUp', 'ArrowRight']));
  assert.ok(diagonal.x > 0 && diagonal.y < 0);
  assert.ok(Math.abs(Math.hypot(diagonal.x, diagonal.y) - 1) < 1e-12);
});
