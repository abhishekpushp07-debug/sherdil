import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { describe } from '../../src/app/cards.ts';
import { fireWeapons, updateShots } from '../../src/core/combat.ts';
import { DT, WEAPONS } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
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

test('insas: rate changes', () => {
  function triggers(powers: Partial<Pick<World['p'], 'gussa' | 'goli' | 'carrying'>>): number {
    const world = makeRange();
    // Level 2's 0.39 second cooldown keeps the expected ratios within one 30 Hz trigger.
    world.p.weapons.insas = 2;
    Object.assign(world.p, powers);
    let count = 0;
    for (let tick = 0; tick < 10 / DT; tick++) {
      tickRange(world);
      count += insasTriggers(world);
    }
    return count;
  }

  const normal = triggers({});
  assert.equal(normal, 25);
  // Keep each modifier active for the entire measurement, independent of its pickup duration.
  const modifiers = [[triggers({ gussa: 11 }), 2], [triggers({ goli: 11 }), 1.5], [triggers({ carrying: 1 }), 0.5]] as const;
  for (const [count, multiplier] of modifiers) {
    assert.ok(Math.abs(count - normal * multiplier) <= 1, `rate ${multiplier}, Count: ${count}`);
  }

  function damageOfOneHit(gussa: number): number {
    const world = makeRange();
    world.p.gussa = gussa;
    fireWeapons(world);
    assert.equal(world.shots.length, 1);
    for (let tick = 0; tick < 10 && world.shots.length > 0; tick++) updateShots(world);
    return world.stats.damageDealt;
  }
  const damage = damageOfOneHit(0);
  assert.equal(damage, 9);
  assert.equal(damageOfOneHit(1), damage * 2);
});

test('insas: card text shows the change', () => {
  const world = makeRange();
  world.p.weapons.insas = 0;
  const first = describe({ kind: 'weapon', id: 'insas', toLevel: 1 }, world);
  assert.equal(first.textKey, 'card.insas');
  assert.deepEqual(first.tag, { kind: 'new' });

  world.p.weapons.insas = 7;
  const upgrade = describe({ kind: 'weapon', id: 'insas', toLevel: 8 }, world);
  assert.deepEqual(upgrade.numbers, [
    { key: 'card.num.damage', from: 22, to: 24 },
    { key: 'card.num.wait', from: 0.23, to: 0.2, unit: 's' },
  ]);
});

test('insas: damage is counted under its name', () => {
  const world = makeRange();
  world.p.weapons.insas = 8;
  let damage = 0;
  for (let tick = 0; tick < 10 / DT; tick++) {
    // Each range tick restores the dummies before stepping, so these HP gaps count only this tick's hits.
    tickRange(world);
    for (const dummy of world.enemies) damage += dummy.maxHp - dummy.hp;
  }
  assert.ok(damage > 0);
  assert.equal(world.stats.byWeapon.insas, damage);
  assert.equal(world.stats.damageDealt, damage);
});

test('insas: seconds to kill match', () => {
  // The design estimate assumes every round in a volley reaches the target.
  for (const [level, enemy, expected] of [[1, 'sipahi', 0.6], [8, 'bhaari', 0.2]] as const) {
    const row = WEAPONS.insas.levels[level - 1];
    assert.ok(row);
    const damagePerSecond = row.damage * row.count / row.cooldown;
    const seconds = ENEMIES[enemy].hp / damagePerSecond;
    assert.equal(Math.round(seconds * 10) / 10, expected, `level ${level} against ${enemy}`);
  }
});
