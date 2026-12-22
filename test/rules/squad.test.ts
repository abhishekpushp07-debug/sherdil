import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SAATHI_ORDER } from '../../src/core/data/arsenal.ts';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { applyChoice, rollChoices } from '../../src/core/levelup.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { SaathiKind, World } from '../../src/core/types.ts';

function fresh(saathi: readonly SaathiKind[] = SAATHI_ORDER): World {
  const loadout = loadoutFor([1, 2, 3, 8], 14);
  return createWorld(missionById(1), 7, { ...loadout, saathi });
}

function offeredSaathi(world: World) {
  for (let roll = 0; roll < 500; roll++) {
    const choice = rollChoices(world).find((card) => card.kind === 'saathi');
    if (choice) return choice;
  }
  assert.fail(`No saathi card in 500 rolls with ${world.saathi.length} already present`);
}

test('squad join order', () => {
  const world = fresh();
  for (const kind of SAATHI_ORDER) {
    const choice = offeredSaathi(world);
    assert.equal(choice.add, kind);
    applyChoice(world, choice);
  }
  assert.deepEqual(world.saathi.map(({ kind }) => kind), SAATHI_ORDER);
});

test('squad offers only unlocked kinds', () => {
  const world = fresh(['rifle']);
  const first = offeredSaathi(world);
  assert.equal(first.add, 'rifle');
  applyChoice(world, first);
  const noSquad = fresh([]);
  let sawUpgrade = false;
  for (let roll = 0; roll < 300; roll++) {
    for (const choice of rollChoices(world)) {
      if (choice.kind !== 'saathi') continue;
      assert.equal(choice.add, null);
      sawUpgrade = true;
    }
    assert.ok(rollChoices(noSquad).every((choice) => choice.kind !== 'saathi'));
  }
  assert.ok(sawUpgrade, 'a one-member squad can still upgrade');
  assert.deepEqual(world.saathi.map(({ kind }) => kind), ['rifle']);
});
