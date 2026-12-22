import assert from 'node:assert/strict';
import { test } from 'node:test';
import { clearKeys, keyVector } from '../../src/app/keys.ts';

test('keys: arrows and WASD give a vector', () => {
  assert.deepEqual(keyVector(new Set(['ArrowRight'])), { x: 1, y: 0 });
  assert.deepEqual(keyVector(new Set(['D'])), { x: 1, y: 0 });
  assert.deepEqual(keyVector(new Set(['W'])), { x: 0, y: -1 });
  const diagonal = keyVector(new Set(['ArrowUp', 'ArrowRight']));
  assert.ok(diagonal.x > 0 && diagonal.y < 0);
  assert.ok(Math.abs(Math.hypot(diagonal.x, diagonal.y) - 1) < 1e-12);
});

test('keys: opposite keys cancel', () => {
  const held = new Set(['ArrowLeft', 'D', 'W', 'ArrowDown']);
  assert.deepEqual(keyVector(held), { x: 0, y: 0 });
  const right = new Set(held);
  right.delete('ArrowLeft');
  assert.deepEqual(keyVector(right), { x: 1, y: 0 });
  assert.deepEqual(held, new Set(['ArrowLeft', 'D', 'W', 'ArrowDown']));
  const cleared = clearKeys();
  assert.equal(cleared.size, 0);
  assert.notEqual(cleared, clearKeys());
});
