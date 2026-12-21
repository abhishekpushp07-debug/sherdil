import assert from 'node:assert/strict';
import { test } from 'node:test';
import { nextAttempt, seedFor } from '../../src/app/seed.ts';

test('seed: same inputs give the same seed', () => {
  const seed = seedFor(7, 14, 0xfedcba98);
  assert.equal(seed, seedFor(7, 14, 0xfedcba98));
  assert.equal(seed, seed >>> 0);
});

test('seed: attempts and missions differ', () => {
  const salt = 0xfedcba98;
  const seeds = new Set<number>();
  for (let mission = 0; mission <= 20; mission++) {
    for (let attempt = 1; attempt <= 500; attempt++) {
      const seed = seedFor(mission, attempt, salt);
      assert.ok(!seeds.has(seed), `Repeated seed for mission ${mission}, attempt ${attempt}`);
      seeds.add(seed);
    }
  }
  assert.equal(seeds.size, 10_500);
  assert.ok(!seeds.has(seedFor(21, 1, salt)));
  assert.notEqual(seedFor(10, 20, salt), seedFor(10, 20, salt + 1));
});

test('seed: attempt count rises per mission', () => {
  const empty = Object.freeze({});
  const first = nextAttempt(empty, 2);
  assert.deepEqual(first, { counts: { 2: 1 }, attempt: 1 });
  assert.deepEqual(empty, {});

  const endless = nextAttempt(Object.freeze(first.counts), 21);
  assert.deepEqual(endless, { counts: { 2: 1, 21: 1 }, attempt: 1 });
  const retry = nextAttempt(Object.freeze(endless.counts), 2);
  assert.deepEqual(retry, { counts: { 2: 2, 21: 1 }, attempt: 2 });
  assert.deepEqual(endless.counts, { 2: 1, 21: 1 });
});
