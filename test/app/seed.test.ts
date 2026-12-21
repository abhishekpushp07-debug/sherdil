import assert from 'node:assert/strict';
import { test } from 'node:test';
import { seedFor } from '../../src/app/seed.ts';

test('seed: same inputs give the same seed', () => {
  const seed = seedFor(7, 14, 0xfedcba98);
  assert.equal(seed, seedFor(7, 14, 0xfedcba98));
  assert.equal(seed, seed >>> 0);
});
