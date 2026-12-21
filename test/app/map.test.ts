import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fitMap, mapMarkers } from '../../src/app/map.ts';
import { ENDLESS, missionById } from '../../src/core/data/missions.ts';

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

test('delivery stops have one-based order and stay in route order', () => {
  assert.deepEqual(mapMarkers(missionById(2)), [
    { kind: 'start', pos: { x: 500, y: 5850 } },
    { kind: 'delivery', pos: { x: 500, y: 4300 }, order: 1 },
    { kind: 'delivery', pos: { x: 380, y: 2600 }, order: 2 },
    { kind: 'delivery', pos: { x: 540, y: 700 }, order: 3 },
  ]);
});

test('rescue, hold and climb markers use the objective locations', () => {
  assert.deepEqual(mapMarkers(missionById(14)).slice(1), [
    { kind: 'rescue', pos: { x: 880, y: 1900 } },
    { kind: 'rescue', pos: { x: 320, y: 480 } },
    { kind: 'base', pos: { x: 600, y: 3450 } },
  ]);
  assert.deepEqual(mapMarkers(missionById(6)).slice(1), [{ kind: 'hold', pos: { x: 230, y: 880 } }]);
  const climb = missionById(9);
  assert.deepEqual(mapMarkers(climb).slice(1), [{ kind: 'summit', pos: { x: climb.size.w / 2, y: 260 } }]);
});

test('maps include fixed mission targets and omit other units, drops and boxes', () => {
  assert.deepEqual(mapMarkers(missionById(3)).slice(1), [
    { kind: 'target', pos: { x: 420, y: 1560 } },
    { kind: 'target', pos: { x: 1080, y: 1020 } },
    { kind: 'target', pos: { x: 750, y: 430 } },
  ]);
  assert.deepEqual(mapMarkers(missionById(10)).slice(1), [{ kind: 'boss', pos: { x: 750, y: 360 } }]);
  assert.deepEqual(mapMarkers(ENDLESS), [{ kind: 'start', pos: ENDLESS.start }]);
  const survival = missionById(1);
  assert.deepEqual(mapMarkers(survival), [{ kind: 'start', pos: survival.start }]);
});
