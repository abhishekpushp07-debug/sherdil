import assert from 'node:assert/strict';
import { test } from 'node:test';
import { pick, rnd, rndInt, rndRange, rngNew } from '../../src/core/rng.ts';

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

test('rng: pick throws on empty', () => {
  const r = rngNew(42);
  assert.throws(() => pick(r, []), /empty/);
  assert.equal(pick(r, ['only']), 'only');

  const items = ['first', 'second', 'third'];
  for (let i = 0; i < 10; i++) assert.ok(items.includes(pick(r, items)));
});

test('rng: rndRange stays in bounds', () => {
  const r = rngNew(42);
  for (let i = 0; i < 1_000; i++) {
    const forward = rndRange(r, -5, 5);
    assert.ok(forward >= -5 && forward < 5);
    assert.equal(rndRange(r, 3, 3), 3);
    const reversed = rndRange(r, 5, -5);
    assert.ok(reversed >= -5 && reversed <= 5);
  }
});
