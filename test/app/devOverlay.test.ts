import assert from 'node:assert/strict';
import { test } from 'node:test';
import { meterFrame, meterNew } from '../../src/app/devOverlay.ts';

test('devOverlay: fps meter averages one second', () => {
  const start = 7400;
  const initial = meterNew();
  let meter = meterFrame(initial, start);
  assert.deepEqual(initial, meterNew());
  for (let i = 1; i < 60; i++) {
    meter = meterFrame(meter, start + i * 16.67);
    assert.equal(meter.fps, 0);
  }
  const nextWindow = start + 60 * 16.67;
  meter = meterFrame(meter, nextWindow);
  assert.equal(meter.fps, 60);

  for (let i = 1; i < 30; i++) {
    meter = meterFrame(meter, nextWindow + i * 33.34);
    assert.equal(meter.fps, 60);
  }
  assert.equal(meterFrame(meter, nextWindow + 30 * 33.34).fps, 30);
});
