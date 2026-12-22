import assert from 'node:assert/strict';
import { test } from 'node:test';
import { systemClock, todayIst } from '../../src/platform/clock.ts';

test('clock: India date', () => {
  const noonUtc = Date.UTC(2026, 0, 6, 12);
  assert.equal(todayIst(noonUtc), '2026-01-06');
});

test('clock: India midnight', () => {
  const boundaries = [
    [Date.UTC(2026, 0, 14, 18, 30), '2026-01-14', '2026-01-15'],
    [Date.UTC(2026, 11, 31, 18, 30), '2026-12-31', '2027-01-01'],
    [Date.UTC(2024, 1, 28, 18, 30), '2024-02-28', '2024-02-29'],
    [Date.UTC(2024, 1, 29, 18, 30), '2024-02-29', '2024-03-01'],
  ] as const;
  for (const [midnight, before, after] of boundaries) {
    assert.equal(todayIst(midnight - 1), before);
    assert.equal(todayIst(midnight), after);
  }
  assert.equal(todayIst(Date.UTC(2024, 1, 29, 5, 20)), '2024-02-29');
});

test('clock: now never goes back', () => {
  let wall = Date.UTC(2026, 11, 31, 18, 30);
  let timer = 100;
  const clock = systemClock(() => wall, () => timer);
  assert.equal(clock.today(), '2027-01-01');
  assert.equal(clock.now(), 100);

  wall--;
  timer = 90;
  assert.equal(clock.today(), '2026-12-31');
  assert.equal(clock.now(), 100);

  timer = 120;
  assert.equal(clock.now(), 120);
});
