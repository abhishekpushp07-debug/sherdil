import assert from 'node:assert/strict';
import test from 'node:test';
import { STRINGS } from '../../src/core/data/strings.ts';

test('results: stat labels', () => {
  assert.deepEqual(STRINGS['result.kills'], ['Dher', 'ढेर', 'Kills']);
  assert.deepEqual(STRINGS['result.time'], ['Samay', 'समय', 'Time']);
  assert.deepEqual(STRINGS['result.hurt'], ['Health gayi', 'हेल्थ गई', 'Health lost']);
});
