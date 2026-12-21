import assert from 'node:assert/strict';
import { test } from 'node:test';
import { rnd, rndInt, rngNew } from '../../src/core/rng.ts';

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

test('rng: rndInt stays below n', () => {
  for (const limit of [1, 2, 7, 100]) {
    const r = rngNew(42);
    const seen = new Set<number>();
    for (let i = 0; i < 10_000; i++) {
      const value = rndInt(r, limit);
      assert.ok(Number.isInteger(value) && value >= 0 && value < limit);
      seen.add(value);
    }
    assert.equal(seen.size, limit);
  }
});
