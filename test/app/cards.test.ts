import assert from 'node:assert/strict';
import { test } from 'node:test';
import { PASSIVE_IDS, SAATHI_ORDER, WEAPON_IDS } from '../../src/core/data/arsenal.ts';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { createWorld, step } from '../../src/core/sim.ts';

test('cards: world is frozen until a pick', () => {
  const world = createWorld(missionById(3), 1, loadoutFor([], 0));
  world.status = 'choosing';
  world.choices = [
    { kind: 'weapon', id: 'insas', toLevel: 2 },
    { kind: 'passive', id: 'helmet', toLevel: 1 },
    { kind: 'heal' },
  ];
  assert.ok(world.enemies.length > 0);
  const before = structuredClone(world);

  for (let tick = 0; tick < 20; tick++) step(world, { mx: 1, my: 0, pick: -1 });
  assert.equal(world.tick, before.tick);
  assert.deepEqual(world.p.pos, before.p.pos);
  assert.deepEqual(world.enemies, before.enemies);
  assert.deepEqual(world, before);

  step(world, { mx: 1, my: 0, pick: 0 });
  assert.equal(world.status, 'playing');
  assert.equal(world.p.weapons.insas, 2);
  assert.deepEqual(world.choices, []);
});

test('cards: every card has a name in three languages', () => {
  const ids = [...WEAPON_IDS, ...PASSIVE_IDS, ...SAATHI_ORDER.map(kind => `saathi.${kind}`), 'squad', 'heal'];
  assert.equal(ids.length, 16);
  for (const id of ids) {
    const key = `card.name.${id}`;
    const row = STRINGS[key];
    assert.equal(row?.length, 3, key);
    assert.ok(row?.every(label => label.trim().length > 0), key);
  }
});

test('cards: number labels exist', () => {
  const ids = ['damage', 'wait', 'count', 'area', 'pierce', 'range', 'guard', 'maxhp', 'regen', 'heal', 'power'];
  for (const id of ids) {
    const key = `card.num.${id}`;
    const row = STRINGS[key];
    assert.equal(row?.length, 3, key);
    assert.ok(row?.every(label => label.trim().length > 0), key);
  }
});
