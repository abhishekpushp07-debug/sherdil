import assert from 'node:assert/strict';
import test from 'node:test';
import { toView } from '../../src/app/controls.ts';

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
