import assert from 'node:assert/strict';
import { test } from 'node:test';
import { STICK_OFF, stickDown } from '../../src/app/stick.ts';

test('stick: origin is the first touch', () => {
  assert.deepEqual(stickDown(STICK_OFF, 1, 200, 900), {
    kind: 'on', id: 1, ox: 200, oy: 900, x: 200, y: 900,
  });
});
