import assert from 'node:assert/strict';
import { test } from 'node:test';
import { joshNeed } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { GameEvent, Input } from '../../src/core/types.ts';

const still: Input = { mx: 0, my: 0, pick: -1 };
const fresh = (id: number) => createWorld(missionById(id), 7, expectedLoadout(id));

test('order: mission 1 event types for sixty ticks', () => {
  const world = fresh(1);
  const events: [number, GameEvent['type'][]][] = [];
  for (let tick = 0; tick < 60; tick++) {
    step(world, still);
    if (world.events.length) events.push([world.tick, world.events.map((event) => event.type)]);
  }
  assert.ok(events.length > 0);
  assert.deepEqual(events, [[30, ['radio']]]);
});

test('order: choosing freezes tick and random state', () => {
  const world = fresh(3);
  world.p.xp = joshNeed(1);
  step(world, still);
  assert.equal(world.status, 'choosing');
  const tick = world.tick;
  const randomState = world.rng.s;

  for (let i = 0; i < 30; i++) step(world, still);
  assert.equal(world.status, 'choosing');
  assert.equal(world.tick, tick);
  assert.equal(world.rng.s, randomState);

  step(world, { ...still, pick: 0 });
  assert.equal(world.status, 'playing');
  assert.equal(world.tick, tick);
  step(world, still);
  assert.equal(world.tick, tick + 1);
});
