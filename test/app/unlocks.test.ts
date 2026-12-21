import assert from 'node:assert/strict';
import { test } from 'node:test';
import { ENDLESS, loadoutFor, MISSIONS } from '../../src/core/data/missions.ts';
import { equipmentFor } from '../../src/app/unlocks.ts';

test('unlocks: starting equipment matches the core and ignores noncampaign slots', () => {
  assert.deepEqual(equipmentFor({ stars: {} }), loadoutFor([], 0));
  const stars = { 1: 0, [ENDLESS.id]: 3, 500: 3 };
  assert.deepEqual(equipmentFor({ stars }), loadoutFor([], 0));
});

test('unlocks: equipment for partial and full campaigns matches core order and contents', () => {
  const stars = Object.freeze({ 1: 3, 3: 2, 7: 1, 9: 3, 12: 2, [ENDLESS.id]: 3 });
  assert.deepEqual(equipmentFor({ stars }), loadoutFor([1, 3, 7, 9, 12], 11));
  const ids = MISSIONS.map(m => m.id);
  const full = Object.fromEntries(ids.map(id => [id, 3]));
  assert.deepEqual(equipmentFor({ stars: full }), loadoutFor(ids, 3 * ids.length));
});
