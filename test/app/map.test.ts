import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fitMap } from '../../src/app/map.ts';

test('map fitting centers an extremely tall world and projects its edges', () => {
  const fit = fitMap({ w: 400, h: 10000 }, { x: 20, y: 30, w: 200, h: 400 });
  assert.ok(fit);
  assert.deepEqual(fit.bounds, { x: 112, y: 30, w: 16, h: 400 });
  assert.deepEqual(fit.project({ x: 0, y: 0 }), { x: 112, y: 30 });
  assert.deepEqual(fit.project({ x: 400, y: 10000 }), { x: 128, y: 430 });
});

test('map fitting centers a wide world and applies the same scale on both axes', () => {
  const fit = fitMap({ w: 500, h: 200 }, { x: 30, y: 25, w: 250, h: 200 });
  assert.ok(fit);
  assert.deepEqual(fit.bounds, { x: 30, y: 75, w: 250, h: 100 });
  assert.deepEqual(fit.project({ x: 250, y: 100 }), { x: 155, y: 125 });
});

test('map fitting rejects unusable world and viewport dimensions', () => {
  const viewport = { x: 0, y: 0, w: 200, h: 400 };
  const size = { w: 400, h: 10000 };
  for (const bad of [0, -1, Number.NaN, Number.POSITIVE_INFINITY]) {
    assert.equal(fitMap({ ...size, w: bad }, viewport), null);
    assert.equal(fitMap({ ...size, h: bad }, viewport), null);
    assert.equal(fitMap(size, { ...viewport, w: bad }), null);
    assert.equal(fitMap(size, { ...viewport, h: bad }), null);
  }
});
