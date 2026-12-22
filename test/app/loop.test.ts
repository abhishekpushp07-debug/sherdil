import assert from 'node:assert/strict';
import { test } from 'node:test';
import { loopFrame, loopNew } from '../../src/app/loop.ts';

test('loop: a new loop has an empty bank', () => {
  assert.deepEqual(loopNew(), { bank: 0, last: null, paused: false, speed: 1 });
});

test('loop: first frame runs no ticks', () => {
  const initial = Object.freeze(loopNew());
  assert.deepEqual(loopFrame(initial, 5000), { loop: { ...initial, last: 5000 }, ticks: 0 });
  assert.equal(initial.last, null);
});
