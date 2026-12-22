import assert from 'node:assert/strict';
import { test } from 'node:test';
import { loopFrame, loopNew } from '../../src/app/loop.ts';
import { DT } from '../../src/core/data/arsenal.ts';

test('loop: a new loop has an empty bank', () => {
  assert.deepEqual(loopNew(), { bank: 0, last: null, paused: false, speed: 1 });
});

test('loop: first frame runs no ticks', () => {
  const initial = Object.freeze(loopNew());
  assert.deepEqual(loopFrame(initial, 5000), { loop: { ...initial, last: 5000 }, ticks: 0 });
  assert.equal(initial.last, null);
});

test('loop: banks time and pays whole ticks', () => {
  const start = loopFrame(loopNew(), 5000).loop;
  const first = loopFrame(start, 5050);
  assert.equal(first.ticks, 1);
  assert.ok(Math.abs(first.loop.bank - (0.05 - DT)) < 1e-9);
  const second = loopFrame(first.loop, 5100);
  assert.equal(second.ticks, 2);
  assert.ok(second.loop.bank < 1e-9);

  for (const rate of [60, 144]) {
    let loop = loopFrame(loopNew(), 12_345.25).loop;
    let ticks = 0;
    for (let i = 1; i <= 10 * rate; i++) {
      const frame = loopFrame(loop, 12_345.25 + 1000 * i / rate);
      ticks += frame.ticks;
      loop = frame.loop;
      assert.ok(loop.bank >= 0 && loop.bank < DT);
    }
    assert.equal(ticks, 300, `${rate} Hz`);
    assert.ok(loop.bank < 1e-9);
  }
});
