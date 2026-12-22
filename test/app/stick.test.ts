import assert from 'node:assert/strict';
import { test } from 'node:test';
import { FULL, STICK_OFF, stickDown, stickMove, stickVector } from '../../src/app/stick.ts';

const freshStick = () => stickDown(STICK_OFF, 1, 200, 900);

test('stick: origin is the first touch', () => {
  assert.deepEqual(stickDown(STICK_OFF, 1, 200, 900), {
    kind: 'on', id: 1, ox: 200, oy: 900, x: 200, y: 900,
  });
});

test('stick: 60 px is full deflection', () => {
  assert.equal(FULL, 60);
  const stick = freshStick();
  assert.deepEqual(stickVector(stickMove(stick, 1, 260, 900)), { mx: 1, my: 0 });
  assert.deepEqual(stickVector(stickMove(stick, 1, 230, 900)), { mx: 0.5, my: 0 });
  assert.deepEqual(stickVector(STICK_OFF), { mx: 0, my: 0 });
});
