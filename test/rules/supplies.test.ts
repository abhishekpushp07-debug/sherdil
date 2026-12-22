import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fireWeapons } from '../../src/core/combat.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { updatePickups } from '../../src/core/goals.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { PickupKind, World } from '../../src/core/types.ts';

function fresh(seed = 7): World {
  const world = createWorld(missionById(1), seed, expectedLoadout(1));
  world.pickups = [];
  return world;
}

function collectAtPlayer(world: World, kind: PickupKind): void {
  world.pickups.push({ kind, pos: { ...world.p.pos }, value: 0 });
  updatePickups(world);
}

function assertRifleEffect(world: World, damage: number, rate: number): void {
  const { x, y } = world.p.pos;
  spawn(world, 'bhaari', { x: x + 120, y }, Math.PI, false);
  fireWeapons(world);
  assert.deepEqual(world.shots.map((shot) => shot.damage), [damage]);
  const cooldown = world.p.cd.insas;
  fireWeapons(world);
  assert.equal(world.shots.length, 1);
  assert.ok(Math.abs(cooldown - world.p.cd.insas - rate * DT) < 1e-9);
}

test('power gussa', () => {
  const world = fresh();
  collectAtPlayer(world, 'gussa');
  assert.equal(world.p.gussa, 10);
  assertRifleEffect(world, 18, 2);
});

test('power goli', () => {
  const world = fresh();
  collectAtPlayer(world, 'goli');
  assert.equal(world.p.goli, 6);
  assertRifleEffect(world, 9, 1.5);
});
