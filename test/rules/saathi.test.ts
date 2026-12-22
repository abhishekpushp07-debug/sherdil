import assert from 'node:assert/strict';
import { test } from 'node:test';
import { updateSaathi } from '../../src/core/combat.ts';
import { DT, SAATHI_SLOTS } from '../../src/core/data/arsenal.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { Saathi, SaathiKind, World } from '../../src/core/types.ts';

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

function firedRounds(world: World): number {
  return world.shots.length + world.events.filter((event) => event.type === 'rail' && event.side === 'us').length;
}

function assertRangeAndDelay(kind: SaathiKind, inside: number, outside: number, delay: number, rounds: number): void {
  const near = scenario(kind, inside);
  updateSaathi(near.world);
  assert.equal(firedRounds(near.world), rounds);
  assert.equal(near.ally.cd, delay);
  updateSaathi(near.world);
  assert.equal(firedRounds(near.world), rounds, 'no second volley on the next tick');

  const far = scenario(kind, outside);
  updateSaathi(far.world);
  assert.equal(firedRounds(far.world), 0);
  assert.equal(far.enemy.hp, far.enemy.maxHp);
  assert.equal(far.ally.cd, 0.2);
}

test('saathi rifle delay and range', () => {
  assertRangeAndDelay('rifle', 355, 365, 0.45, 1);
});

test('saathi marksman damage and rounds', () => {
  const { world, enemy } = scenario('marksman', 150);
  updateSaathi(world);
  assert.equal(world.shots.length, 0);
  assert.equal(firedRounds(world), 1);
  assert.equal(enemy.maxHp - enemy.hp, 60);
});

test('saathi marksman delay and range', () => {
  assertRangeAndDelay('marksman', 575, 585, 2.2, 1);
});

test('saathi gunner damage and rounds', () => {
  const { world } = scenario('gunner', 150);
  updateSaathi(world);
  assert.deepEqual(world.shots.map(({ damage }) => damage), [7, 7, 7]);
});

test('saathi gunner delay and range', () => {
  assertRangeAndDelay('gunner', 315, 325, 0.7, 3);
});

test('saathi medic damage and rounds', () => {
  const { world } = scenario('medic', 150);
  updateSaathi(world);
  assert.deepEqual(world.shots.map(({ damage }) => damage), [6]);
});

test('saathi medic delay and range', () => {
  assertRangeAndDelay('medic', 295, 305, 0.9, 1);
});

test('saathi marksman targets toughest', () => {
  const { world, ally, enemy: stronger } = scenario('marksman', 290);
  const weaker = spawn(world, 'bhaari', { x: ally.pos.x, y: ally.pos.y - 70 }, Math.PI, false);
  weaker.maxHp = 1200;
  weaker.hp = 30;
  world.enemies = [weaker, stronger];

  updateSaathi(world);
  assert.equal(firedRounds(world), 1);
  assert.equal(stronger.maxHp - stronger.hp, 60);
  assert.equal(weaker.hp, 30);
});

test('saathi gunner fan of three', () => {
  const { world } = scenario('gunner', 150);
  updateSaathi(world);
  const angles = world.shots.map(({ vel }) => Math.atan2(vel.y, vel.x));
  assert.equal(angles.length, 3);
  for (const [index, expected] of [-0.12, 0, 0.12].entries()) {
    assert.ok(Math.abs(angles[index]! - expected) <= 0.001, `round ${index + 1}`);
  }
});

test('saathi medic heals and shoots', () => {
  const { world } = scenario('medic', 150);
  world.p.hp = 50;
  for (let tick = 0; tick < 30; tick++) updateSaathi(world);
  assert.ok(Math.abs(world.p.hp - 51.2) <= 0.01);
  assert.ok(world.shots.length > 0);
  assert.ok(world.shots.every(({ damage }) => damage === 6));

  world.p.hp = world.p.maxHp - 0.01;
  for (let tick = 0; tick < 30; tick++) {
    updateSaathi(world);
    assert.ok(world.p.hp <= world.p.maxHp);
  }
  assert.equal(world.p.hp, world.p.maxHp);
});

test('saathi gussa doubles damage', () => {
  for (const [kind, expected] of [['rifle', [20]], ['gunner', [14, 14, 14]]] as const) {
    const normal = scenario(kind, 150);
    const boosted = scenario(kind, 150);
    boosted.world.p.gussa = 5;
    updateSaathi(normal.world);
    updateSaathi(boosted.world);
    assert.deepEqual(boosted.world.shots.map(({ damage }) => damage), expected);
    assert.equal(boosted.ally.cd, normal.ally.cd);
    updateSaathi(normal.world);
    updateSaathi(boosted.world);
    assert.equal(boosted.ally.cd, normal.ally.cd);
    assert.equal(boosted.world.shots.length, expected.length);
  }
});

test('saathi tiranga rate', () => {
  const counts: number[] = [];
  for (const [tiranga, rate, count, delayTicks] of [[0, 1, 22, 14], [20, 1.5, 34, 9]] as const) {
    const { world, ally } = scenario('rifle', 150);
    world.p.tiranga = tiranga;
    const volleys: number[] = [];
    for (let tick = 1; tick <= 300; tick++) {
      const before = world.shots.length;
      updateSaathi(world);
      if (world.shots.length > before) volleys.push(tick);
      if (tick === 2) assert.ok(Math.abs(ally.cd - (0.45 - DT * rate)) < 1e-9);
    }
    assert.equal(volleys.length, count);
    for (let i = 1; i < volleys.length; i++) {
      assert.equal(volleys[i]! - volleys[i - 1]!, delayTicks);
    }
    counts.push(volleys.length);
  }
  const ratio = counts[1]! / counts[0]!;
  assert.ok(ratio >= 1.4 && ratio <= 1.6, `volley ratio: ${ratio}`);
});

test('saathi night sight limit', () => {
  const { world, enemy } = scenario('marksman', 400);
  const night = missionById(5).modifiers.night;
  assert.ok(night);
  world.m = { ...world.m, modifiers: { ...world.m.modifiers, night: { ...night, vision: 200 } } };
  updateSaathi(world);
  assert.equal(firedRounds(world), 0);
  assert.equal(enemy.hp, enemy.maxHp);

  world.goal.flare = 5;
  for (let tick = 0; tick < 7 && enemy.hp === enemy.maxHp; tick++) updateSaathi(world);
  assert.equal(firedRounds(world), 1);
  assert.equal(enemy.maxHp - enemy.hp, 60);
});
