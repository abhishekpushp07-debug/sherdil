import assert from 'node:assert/strict';
import { test } from 'node:test';
import { loopFrame, loopNew, loopPause, loopResume, loopSpeed, MAX_BANK, type Loop } from '../../src/app/loop.ts';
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

test('loop: the bank never exceeds 0.1 s', () => {
  assert.equal(MAX_BANK, 0.1);
  const start = loopFrame(loopNew(), 5000).loop;
  const hitch = loopFrame(start, 5500);
  assert.equal(hitch.ticks, 3);
  assert.equal(hitch.loop.bank, 0);

  const carry = loopFrame(start, 5020).loop;
  assert.ok(carry.bank > 0);
  const withCarry = loopFrame(carry, 5520);
  assert.equal(withCarry.ticks, 3);
  assert.equal(withCarry.loop.bank, 0);

  const backwards = loopFrame(carry, 5010);
  assert.deepEqual(backwards, { loop: carry, ticks: 0 });
  assert.deepEqual(loopFrame(backwards.loop, 5020), { loop: carry, ticks: 0 });
});

test('loop: paused loop runs no ticks', () => {
  const start = loopFrame(loopNew(), 5000).loop;
  const running = Object.freeze(loopFrame(start, 5020).loop);
  const paused = loopPause(running);
  assert.equal(running.paused, false);
  assert.equal(paused.paused, true);

  const first = loopFrame(paused, 6020);
  const second = loopFrame(first.loop, 7020);
  assert.equal(first.ticks, 0);
  assert.equal(second.ticks, 0);
  assert.deepEqual(second.loop, { ...paused, last: 7020 });
});

test('loop: resume does not jump', () => {
  const start = loopFrame(loopNew(), 5000).loop;
  const running = loopFrame(start, 5020).loop;
  const waiting = Object.freeze(loopFrame(loopPause(running), 15020).loop);
  const resumed = loopResume(waiting);
  assert.deepEqual(resumed, { ...waiting, paused: false, last: null });

  const first = loopFrame(resumed, 15036);
  assert.equal(first.ticks, 0);
  assert.equal(first.loop.bank, running.bank);
  assert.equal(loopResume(first.loop), first.loop);
  assert.equal(loopFrame(first.loop, 15050).ticks, 1);
});

test('loop: two away signals need one return', () => {
  const running = loopFrame(loopNew(), 5000).loop;
  const paused = loopPause(running);
  const twice = loopPause(paused);
  assert.equal(twice, paused);

  const first = loopFrame(loopResume(twice), 10000);
  assert.equal(first.ticks, 0);
  assert.equal(loopFrame(first.loop, 10034).ticks, 1);
});

function oneSecond(loop: Loop, hz: number): { loop: Loop; ticks: number } {
  let frame = loopFrame(loop, 0);
  let ticks = 0;
  for (let i = 1; i <= hz; i++) {
    frame = loopFrame(frame.loop, i * 1000 / hz);
    ticks += frame.ticks;
  }
  return { loop: frame.loop, ticks };
}

test('loop: speed scales banked time', () => {
  const start = Object.freeze(loopNew());
  const slow = oneSecond(loopSpeed(start, 0.25), 60);
  const fastLoop = loopSpeed(start, 4);
  const fast = oneSecond(fastLoop, 60);
  assert.equal(start.speed, 1);
  assert.equal(slow.ticks, 7);
  assert.ok(Math.abs(slow.loop.bank - DT / 2) < 1e-9);
  assert.equal(fast.ticks, 120);

  const fastHitch = loopFrame(loopFrame(fastLoop, 0).loop, 500);
  assert.equal(fastHitch.ticks, 3);
  assert.equal(fastHitch.loop.bank, 0);

  assert.equal(oneSecond(loopSpeed(start, 0), 60).ticks, 0);
  assert.equal(loopSpeed(start, -1), start);
  assert.equal(loopSpeed(start, Infinity), start);
});

test('loop: 60 Hz gives 30 ticks', () => {
  assert.equal(oneSecond(loopNew(), 60).ticks, 30);
});

test('loop: 144 Hz gives 30 ticks', () => {
  assert.equal(oneSecond(loopNew(), 144).ticks, 30);
});

test('loop: 30 Hz gives 30 ticks', () => {
  assert.equal(oneSecond(loopNew(), 30).ticks, 30);
});

test('loop: a 2 s stall gives 3 ticks', () => {
  const start = loopFrame(loopNew(), 0).loop;
  const stall = loopFrame(start, 2000);
  assert.equal(stall.ticks, 3);
  assert.equal(stall.loop.bank, 0);

  const next = loopFrame(stall.loop, 2016);
  assert.equal(next.ticks, 0);
  assert.equal(loopFrame(next.loop, 2034).ticks, 1);
});

test('loop: matches the prototype tick count', () => {
  const gaps = [4, 16, 17, 40, 12, 6, 25, 31, 9];
  let now = 0;
  let bank = 0;
  let original = 0;
  let current = 0;
  let loop = loopFrame(loopNew(), now).loop;
  for (let i = 0; i < 600; i++) {
    const gap = gaps[i % gaps.length]!;
    now += gap;
    bank += Math.min(0.1, gap / 1000);
    while (bank >= DT) {
      bank -= DT;
      original++;
    }
    const result = loopFrame(loop, now);
    loop = result.loop;
    current += result.ticks;
  }
  assert.ok(Math.abs(current - now / 1000 * 30) <= 1);
  assert.ok(Math.abs(current - original) <= 1);
});
