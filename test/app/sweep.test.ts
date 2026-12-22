import assert from 'node:assert/strict';
import test from 'node:test';
import { runRow, summarise } from '../../tools/sweep-lib.ts';

test('sweep summary: three known runs give the right medians', () => {
  const results = [
    { won: true, seconds: 120, kills: 3, level: 8 },
    { won: false, seconds: 9, kills: 40, level: 2 },
    { won: true, seconds: 30, kills: 25, level: 6 },
  ];
  assert.deepEqual(summarise(7, results), {
    id: 7, wins: 2, seeds: 3, seconds: 30, kills: 25, level: 6, pace: 60 / 9,
  });
  assert.equal(summarise(7, results.slice(0, 2)).seconds, 120);
});

test('sweep pace: level 7 after 180 seconds is 2 per minute', () => {
  const run = { won: false, seconds: 180, kills: 0, level: 7 };
  assert.equal(summarise(1, [run]).pace, 2);
  assert.equal(summarise(1, [{ ...run, seconds: 0 }]).pace, 0);
  assert.equal(summarise(1, [run, { ...run, level: 5, seconds: 60 }, { ...run, level: 4, seconds: 1 }]).pace, 4);
});

test('sweep run: the same seeds give the same row twice', () => {
  const first = runRow(1, 1);
  assert.deepEqual(first, runRow(1, 1));
  assert.equal(first.id, 1);
  assert.equal(first.seeds, 1);
  assert.ok(first.seconds > 0);
});
