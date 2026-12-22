import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  DEAD, FULL, LEASH, STICK_OFF, gateStick, releaseAll, stickAllowed,
  stickDown, stickDownUnless, stickEvent, stickMove, stickUp, stickVector,
  type Stick, type StickEvent,
} from '../../src/app/stick.ts';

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
  assert.ok(Math.abs(diagonal.mx - diagonal.my) < 1e-12);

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

test('stick: re-centres past 90 px', () => {
  assert.equal(LEASH, 90);
  const moved = stickMove(freshStick(), 1, 350, 900);
  assert.deepEqual(moved, { kind: 'on', id: 1, ox: 260, oy: 900, x: 350, y: 900 });
  assert.deepEqual(stickVector(stickMove(moved, 1, 250, 900)), { mx: -10 / FULL, my: 0 });

  const diagonal = stickMove(freshStick(), 1, 320, 1060);
  assert.deepEqual(diagonal, { kind: 'on', id: 1, ox: 266, oy: 988, x: 320, y: 1060 });
});

test('stick: second finger is ignored', () => {
  const first = Object.freeze(stickMove(freshStick(), 1, 230, 900));
  assert.equal(stickDown(first, 2, 600, 1050), first);
  assert.equal(stickMove(first, 2, 660, 1080), first);
  assert.deepEqual(stickVector(first), { mx: 0.5, my: 0 });
});

test('stick: lifting releases', () => {
  const moving = stickMove(freshStick(), 1, 245, 900);
  assert.equal(stickUp(moving, 2), moving);

  const released = stickUp(moving, 1);
  assert.deepEqual(released, { kind: 'off' });
  assert.equal(released, STICK_OFF);
  assert.deepEqual(stickVector(released), { mx: 0, my: 0 });
});

test('stick: cancel releases', () => {
  const down = stickEvent(STICK_OFF, { kind: 'down', id: 1, x: 200, y: 900 });
  const moving = stickEvent(down, { kind: 'move', id: 1, x: 260, y: 900 });
  assert.deepEqual(stickVector(moving), { mx: 1, my: 0 });
  assert.equal(stickEvent(moving, { kind: 'cancel', id: 2, x: 260, y: 900 }), moving);

  const cancelled = stickEvent(moving, { kind: 'cancel', id: 1, x: 260, y: 900 });
  assert.equal(cancelled, STICK_OFF);
  assert.deepEqual(stickVector(cancelled), { mx: 0, my: 0 });
});

test('stick: blur releases any finger', () => {
  let stick = stickMove(freshStick(), 1, 230, 900);
  assert.deepEqual(stickVector(stick), { mx: 0.5, my: 0 });
  stick = releaseAll();
  assert.equal(stick, STICK_OFF);
  assert.equal(stickMove(stick, 1, 260, 900), STICK_OFF);
});

test('stick: a new touch works after release', () => {
  const old = stickMove(freshStick(), 1, 350, 900);
  const released = stickUp(old, 1);
  const fresh = stickDown(released, 2, 620, 1000);
  assert.deepEqual(fresh, { kind: 'on', id: 2, ox: 620, oy: 1000, x: 620, y: 1000 });
  assert.deepEqual(stickVector(fresh), { mx: 0, my: 0 });
});

test('stick: left and right sides behave alike', () => {
  const left = stickDown(STICK_OFF, 1, 100, 900);
  const right = stickDown(STICK_OFF, 2, 620, 900);
  const leftDrag = stickVector(stickMove(left, 1, 130, 940));
  const rightDrag = stickVector(stickMove(right, 2, 590, 940));
  assert.deepEqual(leftDrag, { mx: 30 / FULL, my: 40 / FULL });
  assert.deepEqual(rightDrag, { mx: -leftDrag.mx, my: leftDrag.my });

  const vertical = { mx: 0, my: -40 / FULL };
  assert.deepEqual(stickVector(stickMove(left, 1, 100, 860)), vertical);
  assert.deepEqual(stickVector(stickMove(right, 2, 620, 860)), vertical);
});

test('stick: synthetic gesture ends clean', () => {
  const events: readonly StickEvent[] = [
    { kind: 'down', id: 1, x: 200, y: 900 },
    { kind: 'move', id: 1, x: 207, y: 900 },
    { kind: 'move', id: 1, x: 350, y: 900 },
    { kind: 'move', id: 1, x: 230, y: 900 },
    { kind: 'down', id: 2, x: 600, y: 1050 },
    { kind: 'move', id: 2, x: 680, y: 1050 },
    { kind: 'up', id: 1, x: 230, y: 900 },
  ];
  const observed: ReturnType<typeof stickVector>[] = [];
  const final = events.reduce<Stick>((stick, event) => {
    const next = stickEvent(stick, event);
    observed.push(stickVector(next));
    return next;
  }, STICK_OFF);

  assert.deepEqual(observed, [
    { mx: 0, my: 0 }, { mx: 0, my: 0 }, { mx: 1, my: 0 },
    { mx: -0.5, my: 0 }, { mx: -0.5, my: 0 }, { mx: -0.5, my: 0 }, { mx: 0, my: 0 },
  ]);
  assert.equal(final, STICK_OFF);
});

test('stick: a tap on a HUD button does nothing', () => {
  const blocked = [{ x: 640, y: 100, w: 60, h: 60 }];
  const down: StickEvent = { kind: 'down', id: 1, x: 670, y: 130 };
  assert.equal(stickDownUnless(STICK_OFF, down, blocked), STICK_OFF);

  const outside = stickDownUnless(STICK_OFF, { ...down, x: 600 }, blocked);
  assert.equal(outside.kind, 'on');
  const crossing = stickMove(outside, down.id, down.x, down.y);
  assert.deepEqual(stickVector(crossing), { mx: 1, my: 0 });
});

test('stick: off while cards or pause are up', () => {
  const moving = stickMove(freshStick(), 1, 230, 900);
  assert.equal(stickAllowed('playing', false), true);
  assert.equal(stickAllowed('choosing', false), false);
  assert.equal(stickAllowed('playing', true), false);
  assert.equal(gateStick(moving, 'playing', false), moving);
  assert.equal(gateStick(moving, 'playing', true), STICK_OFF);

  const choosing = gateStick(moving, 'choosing', false);
  assert.equal(choosing, STICK_OFF);
  const resumed = gateStick(choosing, 'playing', false);
  assert.equal(stickMove(resumed, 1, 260, 900), STICK_OFF);
  assert.deepEqual(stickVector(stickDown(resumed, 1, 260, 900)), { mx: 0, my: 0 });
});
