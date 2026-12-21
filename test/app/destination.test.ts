import assert from 'node:assert/strict';
import { test } from 'node:test';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { destination } from '../../src/render/destination.ts';

const worldFor = (id: number) => createWorld(missionById(id), 1999, loadoutFor([], 0));

test('navigation: delivery follows each stop and clears after the route', () => {
  const world = worldFor(2);
  const { objective } = world.m;
  assert.equal(objective.kind, 'deliver');

  for (const [step, stop] of objective.stops.entries()) {
    world.goal.step = step;
    const target = destination(world);
    assert.deepEqual(target, { kind: 'delivery', pos: stop });
    assert.notEqual(target?.pos, stop);
  }

  world.goal.step = objective.stops.length;
  assert.equal(destination(world), null);
});

test('navigation: offers destinations during card choice and clears terminal objectives', () => {
  const world = worldFor(2);
  world.status = 'choosing';
  assert.equal(destination(world)?.kind, 'delivery');
  world.status = 'won';
  assert.equal(destination(world), null);
  world.status = 'lost';
  assert.equal(destination(world), null);

  for (const id of [1, 3, 10]) assert.equal(destination(worldFor(id)), null);
});
