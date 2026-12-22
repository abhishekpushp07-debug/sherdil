import assert from 'node:assert/strict';
import { test } from 'node:test';
import { resultView } from '../../src/app/results.ts';
import type { RunResult } from '../../src/core/types.ts';

const won: Readonly<RunResult> = {
  mission: 1, seed: 1, won: true, seconds: 65, kills: 350,
  damageTaken: 27, hpLeft: 73, level: 4, leaks: 0, stars: 3,
};

test('results: a won run gives a won view', () => {
  const stats = { mission: 1, seconds: 65, kills: 350, damageTaken: 27 };
  assert.deepEqual(resultView(won, 140), { kind: 'won', ...stats, stars: 3, coins: 140 });
  assert.deepEqual(resultView(won), { kind: 'won', ...stats, stars: 3, coins: 0 });
  assert.deepEqual(resultView({ ...won, won: false, stars: 0 }, 140), { kind: 'lost', ...stats });
});
