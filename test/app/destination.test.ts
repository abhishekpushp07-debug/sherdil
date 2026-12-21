import assert from 'node:assert/strict';
import { test } from 'node:test';
import { VIEW } from '../../src/core/data/arsenal.ts';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { updateGoal } from '../../src/core/goals.ts';
import { createWorld } from '../../src/core/sim.ts';
import { destination } from '../../src/render/destination.ts';
import { camera } from '../../src/render/draw.ts';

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

test('navigation: rescue alternates between each casualty and the base', () => {
  const world = worldFor(14);
  const { objective } = world.m;
  assert.equal(objective.kind, 'rescue');

  for (const casualty of objective.casualties) {
    assert.deepEqual(destination(world), { kind: 'rescue', pos: casualty });

    world.p.pos = { ...casualty };
    world.goal.hold = objective.liftSeconds;
    updateGoal(world, 0);
    assert.deepEqual(destination(world), { kind: 'return', pos: objective.base });

    world.p.pos = { ...objective.base };
    updateGoal(world, 0);
  }

  assert.equal(world.goal.step, objective.casualties.length * 2);
  assert.equal(world.status, 'won');
  assert.equal(destination(world), null);
});

test('navigation: hold guides to the nearest safe point from every side', () => {
  const world = worldFor(6);
  const { objective } = world.m;
  assert.equal(objective.kind, 'hold');
  const { x: left, y: top, w, h } = objective.zone;
  const right = left + w;
  const bottom = top + h;
  const midX = left + w / 2;
  const midY = top + h / 2;

  const cases = [
    [{ x: left - 5, y: midY }, { x: left, y: midY }],
    [{ x: right + 5, y: midY }, { x: right, y: midY }],
    [{ x: midX, y: top - 5 }, { x: midX, y: top }],
    [{ x: midX, y: bottom + 5 }, { x: midX, y: bottom }],
    [{ x: right + 5, y: bottom + 5 }, { x: right, y: bottom }],
  ] as const;
  for (const [from, pos] of cases) {
    world.p.pos = { ...from };
    assert.deepEqual(destination(world), { kind: 'hold', pos });
  }

  world.p.pos = { x: midX, y: midY };
  assert.equal(destination(world), null);
  world.p.pos = { x: left, y: top };
  assert.equal(destination(world), null);
});

test('navigation: summit follows the player across the line as the camera scrolls', () => {
  const world = worldFor(9);
  const { objective } = world.m;
  assert.equal(objective.kind, 'climb');
  const farCamera = camera(world);
  const far = destination(world);
  assert.deepEqual(far, { kind: 'summit', pos: { x: world.p.pos.x, y: objective.summitY } });
  assert.ok(far.pos.y < farCamera.y);

  world.p.pos = { x: world.m.size.w - 60, y: objective.summitY + 10 };
  const nearCamera = camera(world);
  const near = destination(world);
  assert.deepEqual(near, { kind: 'summit', pos: { x: world.p.pos.x, y: objective.summitY } });
  assert.ok(nearCamera.y < farCamera.y);
  assert.ok(near.pos.x >= nearCamera.x && near.pos.x <= nearCamera.x + VIEW.w);
  assert.ok(near.pos.y >= nearCamera.y && near.pos.y <= nearCamera.y + VIEW.h);

  world.p.pos.y = objective.summitY;
  assert.equal(destination(world), null);
  updateGoal(world, 0);
  assert.equal(world.status, 'won');
  assert.equal(destination(world), null);
});
