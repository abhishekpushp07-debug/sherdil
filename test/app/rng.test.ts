import assert from 'node:assert/strict';
import { test } from 'node:test';
import { rnd, rngNew } from '../../src/core/rng.ts';

test('rng: mean is near one half', () => {
  const r = rngNew(42);
  const draws = 10_000;
  let total = 0;
  for (let i = 0; i < draws; i++) {
    const value = rnd(r);
    assert.ok(value >= 0 && value < 1);
    total += value;
  }
  const mean = total / draws;
  assert.ok(mean >= 0.49 && mean <= 0.51, `Mean was ${mean}`);
});
