import assert from 'node:assert/strict';
import { test } from 'node:test';
import { clearKeys, keyVector, moveFrom, padVector } from '../../src/app/keys.ts';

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

test('keys: gamepad stick has a dead zone', () => {
  assert.deepEqual(padVector([0.1, 0]), { x: 0, y: 0 });
  assert.deepEqual(padVector([0.2, -0]), { x: 0, y: 0 });
  assert.deepEqual(padVector([-0.3, 0]), { x: -0.3, y: 0 });
  assert.deepEqual(padVector([]), { x: 0, y: 0 });
  assert.deepEqual(padVector([NaN, 1]), { x: 0, y: 0 });
  const diagonal = padVector([1, 1, -0.6, 0]);
  assert.ok(diagonal.x > 0 && diagonal.y > 0);
  assert.equal(diagonal.x, diagonal.y);
  assert.ok(Math.abs(Math.hypot(diagonal.x, diagonal.y) - 1) < 1e-12);
  const large = padVector([Number.MAX_VALUE, -Number.MAX_VALUE]);
  assert.ok(large.x > 0 && large.y < 0);
  assert.ok(Math.abs(Math.hypot(large.x, large.y) - 1) < 1e-12);
});

test('keys: touch beats keys beats gamepad', () => {
  const touch = { x: 0.25, y: 0.5 };
  const keys = { x: 0, y: -1 };
  const pad = { x: -0.5, y: 0.2 };
  const neutral = { x: 0, y: 0 };
  assert.deepEqual(moveFrom(touch, keys, pad), touch);
  assert.deepEqual(moveFrom(null, keys, pad), keys);
  assert.deepEqual(moveFrom(null, neutral, pad), pad);
  assert.deepEqual(moveFrom(neutral, keys, pad), neutral);
});
