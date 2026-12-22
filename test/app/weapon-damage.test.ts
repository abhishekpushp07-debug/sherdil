import assert from 'node:assert/strict';
import { test } from 'node:test';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';

const fresh = () => createWorld(missionById(1), 1999, expectedLoadout(1));
const zero = { insas: 0, lmg: 0, sniper: 0, grenade: 0, mortar: 0, bofors: 0, bayonet: 0 };

test('stats: a new world has zero damage per weapon', () => {
  const a = fresh(), b = fresh();
  a.stats.byWeapon.insas = 1;
  assert.deepEqual(b.stats.byWeapon, zero);
});
