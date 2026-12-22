import assert from 'node:assert/strict';
import test from 'node:test';
import { summarise } from '../../tools/sweep-lib.ts';

test('sweep summary: three known runs give the right medians', () => {
  const results = [
    { won: true, seconds: 120, kills: 3, level: 8 },
    { won: false, seconds: 9, kills: 40, level: 2 },
    { won: true, seconds: 30, kills: 25, level: 6 },
  ];
  assert.deepEqual(summarise(7, results), {
    id: 7, wins: 2, seeds: 3, seconds: 30, kills: 25, level: 6,
  });
  assert.equal(summarise(7, results.slice(0, 2)).seconds, 120);
});
