import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fit } from '../../src/app/viewport.ts';

test('viewport: fits a 360 by 640 screen', () => {
  assert.deepEqual(fit(360, 640), { scale: 0.5, x: 0, y: 0 });
});

test('viewport: adds bars without stretching', () => {
  assert.deepEqual(fit(360, 800), { scale: 0.5, x: 0, y: 80 });
  assert.deepEqual(fit(500, 640), { scale: 0.5, x: 70, y: 0 });
});
