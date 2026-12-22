import assert from 'node:assert/strict';
import { test } from 'node:test';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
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
