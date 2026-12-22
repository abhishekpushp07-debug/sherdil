import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DT, PLAYER } from '../../src/core/data/arsenal.ts';
import { METRE } from '../../src/render/valley/camera.ts';
import { powderTrail } from '../../src/render/valley/powder.ts';

const stride = PLAYER.speed * DT / METRE;

test('powder follows a fast planted step away from travel', () => {
  const forward = powderTrail(0.6 * stride, -0.8 * stride, 1);
  assert.ok(forward);
  assert.ok(Math.abs(forward.x + 0.6) < 1e-8);
  assert.ok(Math.abs(forward.z - 0.8) < 1e-8);
  assert.equal(forward.strength, 1);
  assert.deepEqual(powderTrail(0, stride * 2, 2), powderTrail(0, stride, 1));
  const less = powderTrail(0, stride * 0.75, 1);
  assert.ok(less && less.strength > 0 && less.strength < forward.strength);
});

test('powder ignores shuffles, repeated draws and large jumps', () => {
  assert.equal(powderTrail(0, stride * 0.5, 1), null);
  assert.equal(powderTrail(0, 0, 1), null);
  assert.equal(powderTrail(0, stride, 0), null);
  assert.equal(powderTrail(0, stride, -1), null);
  assert.equal(powderTrail(0, stride * 4, 4), null);
  assert.equal(powderTrail(0, stride * 1.5, 1), null);
  assert.equal(powderTrail(0, Number.NaN, 1), null);
});
