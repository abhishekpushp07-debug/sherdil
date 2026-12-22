import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DEAD, FULL, STICK_OFF, stickDown, stickMove, stickVector } from '../../src/app/stick.ts';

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

test('stick: vector never exceeds 1', () => {
  const diagonal = stickVector(stickMove(freshStick(), 1, 280, 980));
  assert.ok(Math.abs(Math.hypot(diagonal.mx, diagonal.my) - 1) < 1e-12);
  assert.equal(diagonal.mx, diagonal.my);

  const uneven = stickVector(stickMove(freshStick(), 1, 201, 1031));
  assert.ok(Math.hypot(uneven.mx, uneven.my) <= 1);
  assert.ok(Math.abs(uneven.my / uneven.mx - 131) < 1e-9);
});

test('stick: 8 px dead zone', () => {
  assert.equal(DEAD, 8);
  const stick = freshStick();
  assert.deepEqual(stickVector(stickMove(stick, 1, 207, 900)), { mx: 0, my: 0 });
  assert.deepEqual(stickVector(stickMove(stick, 1, 208, 900)), { mx: 8 / FULL, my: 0 });
  assert.deepEqual(stickVector(stickMove(stick, 1, 209, 900)), { mx: 9 / FULL, my: 0 });
  assert.deepEqual(stickVector(stickMove(stick, 1, 206, 906)), { mx: 6 / FULL, my: 6 / FULL });
});
