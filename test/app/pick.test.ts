import assert from 'node:assert/strict';
import { test } from 'node:test';
import { joshNeed } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld, step } from '../../src/core/sim.ts';

const still = { mx: 0, my: 0, pick: -1 };

function choosingWorld() {
  const world = createWorld(missionById(3), 7, expectedLoadout(3));
  world.p.xp = joshNeed(1);
  step(world, still);
  assert.equal(world.status, 'choosing');
  assert.ok(world.choices.length > 0);
  return world;
}

test('pick: index out of range throws', () => {
  const world = choosingWorld();
  assert.throws(() => step(world, { ...still, pick: 9 }), /\bchoice\b/i);
  assert.equal(world.status, 'choosing');
});

test('pick: negative waits and fraction throws', () => {
  const world = choosingWorld();
  const choices = structuredClone(world.choices);
  const level = world.p.level;

  step(world, still);
  assert.deepEqual(world.choices, choices);
  assert.equal(world.p.level, level);
  assert.equal(world.status, 'choosing');

  assert.throws(() => step(world, { ...still, pick: 0.5 }), /\bchoice\b/i);
  assert.deepEqual(world.choices, choices);
  assert.equal(world.p.level, level);
  assert.equal(world.status, 'choosing');
});
