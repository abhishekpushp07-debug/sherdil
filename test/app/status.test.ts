import assert from 'node:assert/strict';
import test from 'node:test';
import { DT } from '../../src/core/data/arsenal.ts';
import { ENDLESS, loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { STOP_R, updateGoal } from '../../src/core/goals.ts';
import { createWorld } from '../../src/core/sim.ts';
import { missionClock, objectiveStatus } from '../../src/render/status.ts';

function worldFor(id: number) {
  return createWorld(missionById(id), 1, loadoutFor([], 0));
}

test('status: survival and hold clocks show the final second through the finish', () => {
  const world = worldFor(1);
  assert.deepEqual(missionClock(world), { kind: 'remaining', seconds: 180 });
  world.tick = Math.round(179 / DT);
  assert.deepEqual(missionClock(world), { kind: 'remaining', seconds: 1 });
  world.tick = Math.round(180 / DT) - 1;
  assert.equal(missionClock(world).seconds, 1);
  world.tick++;
  assert.equal(missionClock(world).seconds, 0);
  world.tick++;
  assert.equal(missionClock(world).seconds, 0);
  assert.deepEqual(missionClock(worldFor(6)), { kind: 'remaining', seconds: 210 });
});

test('status: other missions and long Endless runs show whole elapsed seconds', () => {
  const delivery = worldFor(2);
  delivery.tick = Math.round(25 / DT) - 1;
  assert.deepEqual(missionClock(delivery), { kind: 'elapsed', seconds: 24 });
  delivery.tick++;
  assert.equal(missionClock(delivery).seconds, 25);

  const endless = worldFor(ENDLESS.id);
  assert.deepEqual(missionClock(endless), { kind: 'elapsed', seconds: 0 });
  endless.tick = Math.round(359999 / DT) + 1;
  assert.deepEqual(missionClock(endless), { kind: 'elapsed', seconds: 359999 });
});

test('status: delivery shows the next stop, remaining stops and hold progress retained outside', () => {
  const world = worldFor(2);
  assert.deepEqual(objectiveStatus(world), { kind: 'deliver', stop: 1, total: 3, remainingStops: 3, holdSeconds: 8 });
  world.goal.step = 1;
  world.goal.hold = 2.25;
  updateGoal(world, 0);
  assert.deepEqual(objectiveStatus(world), { kind: 'deliver', stop: 2, total: 3, remainingStops: 2, holdSeconds: 5.75 });
  world.goal.step = 3;
  assert.deepEqual(objectiveStatus(world), { kind: 'deliver', stop: null, total: 3, remainingStops: 0, holdSeconds: 0 });
});

test('status: rescue follows the approach, lift and return for two casualties', () => {
  const world = worldFor(14);
  const { objective } = world.m;
  assert.equal(objective.kind, 'rescue');
  const [first, second] = objective.casualties;
  assert.ok(first && second);
  assert.deepEqual(objectiveStatus(world), { kind: 'rescue', phase: 'approach', casualty: 1, total: 2, liftSeconds: 5 });

  world.p.pos = { x: first.x + STOP_R, y: first.y };
  world.goal.hold = 2;
  assert.deepEqual(objectiveStatus(world), { kind: 'rescue', phase: 'lift', casualty: 1, total: 2, liftSeconds: 3 });
  world.p.pos.x++;
  assert.deepEqual(objectiveStatus(world), { kind: 'rescue', phase: 'approach', casualty: 1, total: 2, liftSeconds: 3 });
  world.p.pos = first;
  world.goal.hold = objective.liftSeconds - DT / 2;
  updateGoal(world, 0);
  assert.deepEqual(objectiveStatus(world), { kind: 'rescue', phase: 'return', casualty: 1, total: 2, liftSeconds: 0 });

  world.p.pos = objective.base;
  updateGoal(world, 0);
  assert.deepEqual(objectiveStatus(world), { kind: 'rescue', phase: 'approach', casualty: 2, total: 2, liftSeconds: 5 });
  world.p.pos = second;
  world.goal.hold = objective.liftSeconds - DT / 2;
  updateGoal(world, 0);
  assert.deepEqual(objectiveStatus(world), { kind: 'rescue', phase: 'return', casualty: 2, total: 2, liftSeconds: 0 });
  world.p.pos = objective.base;
  updateGoal(world, 0);
  assert.deepEqual(objectiveStatus(world), { kind: 'rescue', phase: 'complete', casualty: null, total: 2, liftSeconds: 0 });
});

test('status: bridge grace hits zero at the exact boundary and fails after it', () => {
  const world = worldFor(6);
  const { objective } = world.m;
  assert.equal(objective.kind, 'hold');
  assert.deepEqual(objectiveStatus(world), { kind: 'hold', leaks: 0, maxLeaks: 12, graceSeconds: null, failed: false });
  world.p.pos.x = objective.zone.x - 1;
  world.goal.outside = 1.5;
  assert.deepEqual(objectiveStatus(world), { kind: 'hold', leaks: 0, maxLeaks: 12, graceSeconds: 2.5, failed: false });

  world.goal.outside = objective.graceSeconds - DT;
  updateGoal(world, 0);
  assert.deepEqual(objectiveStatus(world), { kind: 'hold', leaks: 0, maxLeaks: 12, graceSeconds: 0, failed: false });
  assert.equal(world.status, 'playing');
  updateGoal(world, 0);
  assert.deepEqual(objectiveStatus(world), { kind: 'hold', leaks: 0, maxLeaks: 12, graceSeconds: 0, failed: true });
  assert.equal(world.status, 'lost');
});

test('status: the maximum leak count already loses the hold objective', () => {
  const world = worldFor(6);
  world.goal.leaks = 11;
  updateGoal(world, 0);
  assert.deepEqual(objectiveStatus(world), { kind: 'hold', leaks: 11, maxLeaks: 12, graceSeconds: null, failed: false });
  world.goal.leaks++;
  updateGoal(world, 0);
  assert.deepEqual(objectiveStatus(world), { kind: 'hold', leaks: 12, maxLeaks: 12, graceSeconds: null, failed: true });
  assert.equal(world.status, 'lost');
});

test('status: destroy objectives count only live fixed mission targets', () => {
  const world = worldFor(3);
  assert.deepEqual(objectiveStatus(world), { kind: 'destroy', remaining: 3 });
  const first = world.enemies[0];
  assert.ok(first);
  first.hp = 0;
  spawn(world, 'bunker', world.p.pos, 0, false);
  world.tick = 1;
  spawn(world, 'sipahi', world.p.pos, 0, true);
  assert.deepEqual(objectiveStatus(world), { kind: 'destroy', remaining: 2 });
});

test('status: target counts and boss shield state change independently', () => {
  const world = worldFor(10);
  const boss = world.enemies.find(({ kind }) => kind === 'boss');
  assert.ok(boss);
  assert.deepEqual(objectiveStatus(world), { kind: 'boss', remaining: 1, shielded: true });

  for (const enemy of world.enemies) if (enemy.kind === 'bunker') enemy.hp = 0;
  assert.deepEqual(objectiveStatus(world), { kind: 'boss', remaining: 1, shielded: false });

  world.tick = 1;
  spawn(world, 'bunker', world.p.pos, 0, false);
  assert.deepEqual(objectiveStatus(world), { kind: 'boss', remaining: 1, shielded: true });
  boss.hp = 0;
  assert.deepEqual(objectiveStatus(world), { kind: 'boss', remaining: 0, shielded: false });
});

test('status: summit distance displays one meter until reaching the finish line', () => {
  const world = worldFor(9);
  const { objective } = world.m;
  assert.equal(objective.kind, 'climb');
  world.p.pos.y = objective.summitY + 10;
  assert.deepEqual(objectiveStatus(world), { kind: 'climb', meters: 1 });
  world.p.pos.y = objective.summitY + 0.01;
  assert.deepEqual(objectiveStatus(world), { kind: 'climb', meters: 1 });
  updateGoal(world, 0);
  assert.equal(world.status, 'playing');
  world.p.pos.y = objective.summitY;
  assert.deepEqual(objectiveStatus(world), { kind: 'climb', meters: 0 });
  updateGoal(world, 0);
  assert.equal(world.status, 'won');
  world.p.pos.y--;
  assert.deepEqual(objectiveStatus(world), { kind: 'climb', meters: 0 });
});
