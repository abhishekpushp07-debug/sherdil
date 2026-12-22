import assert from 'node:assert/strict';
import { test } from 'node:test';
import { updateSaathi } from '../../src/core/combat.ts';
import { SAATHI_SLOTS } from '../../src/core/data/arsenal.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { Saathi, SaathiKind } from '../../src/core/types.ts';

function scenario(kind: SaathiKind, distance: number) {
  const world = createWorld(missionById(1), 7, { weapons: ['insas'], passives: [], saathi: [kind] });
  const slot = SAATHI_SLOTS[0];
  const pos = { x: world.p.pos.x + slot.x, y: world.p.pos.y + slot.y };
  const ally: Saathi = { kind, pos, cd: 0 };
  world.saathi.push(ally);
  const enemy = spawn(world, 'bhaari', { x: pos.x + distance, y: pos.y }, Math.PI, false);
  enemy.hp = enemy.maxHp = 1000;
  return { world, ally, enemy };
}

test('saathi rifle damage and rounds', () => {
  const { world } = scenario('rifle', 150);
  updateSaathi(world);
  assert.deepEqual(world.shots.map(({ damage }) => damage), [10]);
});
