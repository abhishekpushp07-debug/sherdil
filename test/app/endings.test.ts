import assert from 'node:assert/strict';
import { test } from 'node:test';
import { canSkip, flagPose, soldierPoint } from '../../src/app/endings.ts';

test('flag: unfold takes two seconds', () => {
  assert.deepEqual(flagPose(-1), { walk: 0, pole: 0, cloth: 0, done: false });
  assert.deepEqual(flagPose(1.5), { walk: 0.5, pole: 0, cloth: 0, done: false });
  assert.deepEqual(flagPose(3), { walk: 1, pole: 0, cloth: 0, done: false });
  assert.deepEqual(flagPose(3.75), { walk: 1, pole: 0.5, cloth: 0, done: false });
  assert.deepEqual(flagPose(4.5), { walk: 1, pole: 1, cloth: 0, done: false });
  assert.deepEqual(flagPose(5.5), { walk: 1, pole: 1, cloth: 0.5, done: false });
  assert.deepEqual(flagPose(6.5), { walk: 1, pole: 1, cloth: 1, done: false });
  assert.equal(flagPose(7.9).done, false);
  assert.deepEqual(flagPose(8), { walk: 1, pole: 1, cloth: 1, done: true });
  assert.deepEqual(flagPose(100), flagPose(8));
  assert.deepEqual(flagPose(NaN), flagPose(0));
  assert.equal(canSkip(1.9), false);
  assert.equal(canSkip(2), true);
  assert.equal(canSkip(NaN), false);
});

test('flag: soldier walks to the top', () => {
  assert.deepEqual(soldierPoint(0), { x: 320, y: 860 });
  assert.deepEqual(soldierPoint(1.5), { x: 320, y: 710 });
  const summit = soldierPoint(3);
  assert.deepEqual(summit, { x: 320, y: 560 });
  for (const time of [3.1, 4.5, 6.5, 8, 9]) assert.deepEqual(soldierPoint(time), summit);
});
