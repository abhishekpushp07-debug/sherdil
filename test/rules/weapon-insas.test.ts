import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { fireWeapons, updateShots } from '../../src/core/combat.ts';
import { DT, WEAPONS } from '../../src/core/data/arsenal.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { World } from '../../src/core/types.ts';
import { makeRange, tickRange } from '../../tools/range.ts';

test('insas: levels match design', () => {
  const text = readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8');
  const design = JSON.parse(text) as { weapons: { id: string; levels: unknown[] }[] };
  const insas = design.weapons.find(({ id }) => id === 'insas');
  assert.ok(insas);
  assert.equal(insas.levels.length, 8);
  assert.deepEqual(WEAPONS.insas.levels, insas.levels);
});

function insasTriggers(world: World): number {
  return world.events.filter((event) => event.type === 'fire' && event.weapon === 'insas').length;
}

function firstVolley(world: World) {
  step(world, { mx: 0, my: 0, pick: -1 });
  assert.equal(insasTriggers(world), 1);
  return world.shots;
}

test('insas: level 1 pattern', () => {
  const world = makeRange();
  const nearest = world.enemies[0]!;
  nearest.pos = { x: world.p.pos.x + 70, y: world.p.pos.y + 40 };
  world.enemies.reverse();

  const shots = firstVolley(world);
  assert.equal(shots.length, 1);
  const shot = shots[0]!;
  assert.equal(shot.side, 'us');
  assert.equal(shot.src, 'insas');
  assert.equal(shot.damage, 9);
  assert.equal(shot.pierce, 0);
  assert.ok(Math.abs(Math.atan2(shot.vel.y, shot.vel.x) - Math.atan2(40, 70)) < 1e-9);
});

test('insas: level 8 pattern', () => {
  const world = makeRange();
  world.p.weapons.insas = 8;
  const shots = firstVolley(world);
  assert.equal(shots.length, 3);
  for (const [i, shot] of shots.entries()) {
    assert.equal(shot.src, 'insas');
    assert.equal(shot.damage, 24);
    assert.equal(shot.pierce, 3);
    const spread = (i - 1) * 0.09;
    assert.ok(Math.abs(Math.atan2(shot.vel.y, shot.vel.x) - spread) < 1e-9);
  }
});

test('insas: waits with no target', () => {
  const world = makeRange();
  const [dummy] = world.enemies.splice(0);
  assert.ok(dummy);
  for (let tick = 0; tick < 2 / DT; tick++) {
    tickRange(world);
    assert.equal(world.shots.length, 0);
    assert.equal(world.blasts.length, 0);
    assert.ok(!world.events.some((event) => event.type === 'fire' || event.type === 'rail'));
  }

  world.enemies.push(dummy);
  let triggers = 0;
  for (let tick = 0; tick < 0.2 / DT; tick++) {
    tickRange(world);
    triggers += insasTriggers(world);
  }
  assert.equal(triggers, 1);
});

test('insas: range and night limit', () => {
  const day = makeRange();
  const night = createWorld(missionById(5), 1999, day.loadout);
  for (const [world, outside, inside] of [[day, 401, 399], [night, 300, 249]] as const) {
    // Exercise only aiming and travel, so a wave, flare or moving target cannot enter range.
    world.goal.flare = 0;
    world.enemies = [];
    const dummy = spawn(world, 'sipahi', { x: world.p.pos.x + outside, y: world.p.pos.y }, Math.PI, false);
    for (let tick = 0; tick < 2 / DT; tick++) {
      fireWeapons(world);
      updateShots(world);
    }
    assert.equal(dummy.hp, dummy.maxHp);
    assert.equal(insasTriggers(world), 0);

    dummy.pos.x = world.p.pos.x + inside;
    world.p.cd.insas = 0;
    fireWeapons(world);
    assert.equal(insasTriggers(world), 1);
  }
});

test('insas: a round stops after piercing', () => {
  for (const [level, expected] of [[1, [9, 0, 0, 0, 0]], [8, [24, 24, 24, 24, 0]]] as const) {
    const world = makeRange();
    world.p.weapons.insas = level;
    world.enemies = [];
    const dummies = [70, 115, 160, 205, 250].map((distance) => {
      const dummy = spawn(world, 'sipahi', { x: world.p.pos.x + distance, y: world.p.pos.y }, Math.PI, false);
      dummy.hp = dummy.maxHp = 1000;
      return dummy;
    });
    fireWeapons(world);
    const middle = world.shots[Math.floor(world.shots.length / 2)];
    assert.ok(middle);
    world.shots = [middle];
    for (let tick = 0; tick < 30 && world.shots.length > 0; tick++) updateShots(world);
    assert.deepEqual(dummies.map((dummy) => dummy.maxHp - dummy.hp), expected);
    assert.equal(world.shots.length, 0);
  }
});
