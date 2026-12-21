import assert from 'node:assert/strict';
import { test } from 'node:test';
import { ENDLESS, loadoutFor, MISSIONS } from '../../src/core/data/missions.ts';
import { equipmentFor, newUnlocks, nextMilestone } from '../../src/app/unlocks.ts';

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

function campaign(total: number) {
  const stars: Record<number, number> = {};
  for (let id = 1; total > 0; id++, total -= 3) stars[id] = Math.min(3, total);
  return { stars };
}

test('unlocks: each milestone shows remaining stars until exactly the reward threshold', () => {
  for (const [total, stars, remaining, kind, id] of [
    [0, 6, 6, 'weapon', 'sniper'], [5, 6, 1, 'weapon', 'sniper'],
    [6, 10, 4, 'passive', 'helmet'], [9, 10, 1, 'passive', 'helmet'],
    [10, 14, 4, 'passive', 'dawai'], [13, 14, 1, 'passive', 'dawai'],
  ] as const) {
    assert.deepEqual(nextMilestone(campaign(total)), { stars, remaining, reward: { kind, id } });
  }
  for (const total of [14, 15, 60]) assert.equal(nextMilestone(campaign(total)), null);
});

const none = { weapons: [], passives: [], saathi: [] };

test('unlocks: first clear and a star milestone can award two weapons in one run', () => {
  const before = campaign(3), after = campaign(6);
  assert.deepEqual(newUnlocks(before, after), { ...none, weapons: ['grenade', 'sniper'] });
  assert.deepEqual(newUnlocks(after, after), none);
  assert.deepEqual(newUnlocks(after, before), none);
});

test('unlocks: improved stars grant only the newly reached reward', () => {
  assert.deepEqual(newUnlocks(campaign(5), campaign(6)), { ...none, weapons: ['sniper'] });
  assert.deepEqual(newUnlocks(campaign(7), campaign(8)), none);
});

test('unlocks: both companions and the star passive appear once on the same first clear', () => {
  const stars = { 1: 3, 2: 2, 3: 2, 4: 2, 5: 1, 6: 1, 7: 1, 8: 1 };
  const after = { stars: { ...stars, 9: 1 } };
  assert.deepEqual(newUnlocks({ stars }, after), {
    ...none, passives: ['dawai'], saathi: ['gunner', 'medic'],
  });
  assert.deepEqual(newUnlocks(after, { stars: { ...stars, 9: 3 } }), none);
});
