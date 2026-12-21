import assert from 'node:assert/strict';
import test from 'node:test';
import { createControls, movement, moveStick, releaseStick, setMovementKey, startStick, toView } from '../../src/app/controls.ts';

test('maps the centered view and rejects horizontal letterboxing', () => {
  const bounds = { left: 10, top: 20, width: 500, height: 640 };
  assert.deepEqual(toView({ clientX: 260, clientY: 340 }, bounds), { x: 360, y: 640 });
  assert.deepEqual(toView({ clientX: 80, clientY: 20 }, bounds), { x: 0, y: 0 });
  assert.deepEqual(toView({ clientX: 440, clientY: 660 }, bounds), { x: 720, y: 1280 });
  assert.equal(toView({ clientX: 79, clientY: 340 }, bounds), null);
  assert.equal(toView({ clientX: 441, clientY: 340 }, bounds), null);
  assert.equal(toView({ clientX: 260, clientY: 661 }, bounds), null);
});

test('maps custom dimensions and extends coordinates only for captured moves', () => {
  const bounds = { left: 10, top: 20, width: 200, height: 300 };
  const view = { w: 400, h: 200 };
  assert.deepEqual(toView({ clientX: 110, clientY: 120 }, bounds, view), { x: 200, y: 0 });
  assert.deepEqual(toView({ clientX: 110, clientY: 220 }, bounds, view), { x: 200, y: 200 });
  assert.equal(toView({ clientX: 110, clientY: 119 }, bounds, view), null);
  assert.equal(toView({ clientX: 110, clientY: 221 }, bounds, view), null);
  assert.deepEqual(toView({ clientX: 0, clientY: 240 }, bounds, view, true), { x: -20, y: 240 });
  assert.equal(toView({ clientX: 110, clientY: 120 }, { ...bounds, width: 0 }, view, true), null);
  assert.equal(toView({ clientX: 110, clientY: 120 }, bounds, { w: 400, h: 0 }), null);
});

test('only the pointer that starts the stick can move or release it', () => {
  const idle = createControls();
  const origin = { x: 100, y: 200 };
  const pressed = startStick(idle, 0, origin);
  assert.deepEqual(pressed.stick, { pointerId: 0, origin, handle: origin });
  assert.equal(idle.stick, null);
  assert.equal(startStick(pressed, 7, { x: 400, y: 800 }), pressed);
  assert.equal(moveStick(pressed, 7, { x: 400, y: 800 }), pressed);
  assert.equal(releaseStick(pressed, 7), pressed);

  const moved = moveStick(pressed, 0, { x: 110, y: 220 });
  assert.deepEqual(moved.stick?.handle, { x: 110, y: 220 });
  assert.deepEqual(pressed.stick?.handle, origin);
  const released = releaseStick(moved, 0);
  assert.equal(released.stick, null);
  assert.equal(moveStick(released, 0, origin), released);
  assert.equal(startStick(released, 7, origin).stick?.pointerId, 7);
});

test('caps captured movement at a 60-pixel radius beyond the view', () => {
  const bounds = { left: 0, top: 0, width: 720, height: 1280 };
  const outside = toView({ clientX: -100, clientY: -50 }, bounds, undefined, true);
  assert.ok(outside);
  const pressed = startStick(createControls(), 1, { x: 20, y: 40 });
  const moved = moveStick(pressed, 1, outside);
  assert.deepEqual(moved.stick?.handle, { x: -28, y: 4 });
  assert.equal(createControls().stick, null);
});

test('keyboard directions normalize diagonals and resolve opposing keys', () => {
  const idle = createControls();
  assert.equal(setMovementKey(idle, '1', true), idle);
  const up = setMovementKey(idle, 'W', true);
  assert.deepEqual(movement(up), { x: 0, y: -1 });
  assert.equal(setMovementKey(up, 'w', true), up);

  const diagonal = setMovementKey(up, 'ArrowRight', true);
  assert.deepEqual(movement(diagonal), { x: Math.SQRT1_2, y: -Math.SQRT1_2 });
  const opposed = setMovementKey(diagonal, 'a', true);
  assert.deepEqual(movement(opposed), { x: 0, y: -1 });

  const down = setMovementKey(opposed, 's', true);
  assert.deepEqual(movement(down), { x: 0, y: 0 });
  assert.deepEqual(movement(setMovementKey(down, 'w', false)), { x: 0, y: 1 });
  assert.deepEqual(movement(idle), { x: 0, y: 0 });
});

test('releasing a direction alias keeps its other key active', () => {
  const arrow = setMovementKey(createControls(), 'ArrowLeft', true);
  const both = setMovementKey(arrow, 'a', true);
  const letter = setMovementKey(both, 'ArrowLeft', false);
  assert.deepEqual(movement(letter), { x: -1, y: 0 });
  assert.deepEqual(movement(setMovementKey(letter, 'a', false)), { x: 0, y: 0 });
});

test('the active stick has priority and releasing it restores held keyboard movement', () => {
  const keyboard = setMovementKey(createControls(), 'ArrowDown', true);
  const centered = startStick(keyboard, 4, { x: 100, y: 200 });
  assert.deepEqual(movement(centered), { x: 0, y: 0 });
  const moved = moveStick(centered, 4, { x: 130, y: 200 });
  assert.deepEqual(movement(moved), { x: 0.5, y: 0 });

  const keyboardDiagonal = setMovementKey(moved, 'd', true);
  assert.deepEqual(movement(keyboardDiagonal), { x: 0.5, y: 0 });
  assert.deepEqual(movement(releaseStick(keyboardDiagonal, 4)), { x: Math.SQRT1_2, y: Math.SQRT1_2 });

  const reset = createControls();
  assert.equal(reset.stick, null);
  assert.deepEqual(movement(reset), { x: 0, y: 0 });
});
