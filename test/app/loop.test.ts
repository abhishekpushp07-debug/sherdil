import assert from 'node:assert/strict';
import { test } from 'node:test';
import { loopNew } from '../../src/app/loop.ts';

test('loop: a new loop has an empty bank', () => {
  assert.deepEqual(loopNew(), { bank: 0, last: null, paused: false, speed: 1 });
});
