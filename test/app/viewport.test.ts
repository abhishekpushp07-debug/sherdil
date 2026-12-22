import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fit, ratio } from '../../src/app/viewport.ts';

test('viewport: fits a 360 by 640 screen', () => {
  assert.deepEqual(fit(360, 640), { scale: 0.5, x: 0, y: 0 });
});

test('viewport: adds bars without stretching', () => {
  assert.deepEqual(fit(360, 800), { scale: 0.5, x: 0, y: 80 });
  assert.deepEqual(fit(500, 640), { scale: 0.5, x: 70, y: 0 });
});

test('viewport: ratio is capped at 2', () => {
  assert.equal(ratio(1), 1);
  assert.equal(ratio(2), 2);
  assert.equal(ratio(3.5), 2);
  assert.equal(ratio(0.75), 0.75);
  for (const invalid of [undefined, 0, -1, NaN, Infinity]) assert.equal(ratio(invalid), 1);
});
