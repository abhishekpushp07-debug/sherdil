import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { describe } from '../../src/app/cards.ts';
import { fireWeapons, updateShots } from '../../src/core/combat.ts';
import { DT, WEAPONS } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { Shot, World } from '../../src/core/types.ts';
import { makeRange, tickRange } from '../../tools/range.ts';

test('lmg: levels match design', () => {
  const text = readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8');
  const design = JSON.parse(text) as { weapons: { id: string; levels: unknown[] }[] };
  const lmg = design.weapons.find(({ id }) => id === 'lmg');
  assert.ok(lmg);
  assert.equal(lmg.levels.length, 8);
  assert.deepEqual(WEAPONS.lmg.levels, lmg.levels);
});

function lmgRange(level = 1): World {
  const world = makeRange();
  world.p.weapons.insas = 0;
  world.p.weapons.lmg = level;
  return world;
}

function lmgTriggers(world: World): number {
  return world.events.filter((event) => event.type === 'fire' && event.weapon === 'lmg').length;
}

function assertEvenRing(shots: readonly Shot[], count: number): void {
  assert.equal(shots.length, count);
  const angles = shots.map(({ vel }) => Math.atan2(vel.y, vel.x)).sort((a, b) => a - b);
  for (const [i, angle] of angles.entries()) {
    const next = angles[i + 1] ?? angles[0]! + 2 * Math.PI;
    assert.ok(Math.abs(next - angle - 2 * Math.PI / count) < 1e-9);
  }
}

test('lmg: level 1 pattern', () => {
  const world = lmgRange();
  tickRange(world);
  assert.equal(lmgTriggers(world), 1);
  assertEvenRing(world.shots, 5);
  for (const shot of world.shots) {
    assert.equal(shot.src, 'lmg');
    assert.equal(shot.damage, 6);
    assert.equal(shot.pierce, 0);
  }
});

test('lmg: level 8 pattern', () => {
  const world = lmgRange(8);
  tickRange(world);
  assert.equal(lmgTriggers(world), 1);
  assertEvenRing(world.shots, 14);
  for (const shot of world.shots) {
    assert.equal(shot.src, 'lmg');
    assert.equal(shot.damage, 15);
    assert.equal(shot.pierce, 2);
  }
});

test('lmg: waits with no target', () => {
  const world = lmgRange();
  const [dummy] = world.enemies.splice(0);
  assert.ok(dummy);
  for (let tick = 0; tick < 2 / DT; tick++) {
    tickRange(world);
    assert.equal(world.shots.length, 0);
    assert.equal(world.blasts.length, 0);
    assert.ok(!world.events.some((event) => event.type === 'fire' || event.type === 'rail'));
  }

  world.enemies.push(dummy);
  let bursts = 0;
  for (let tick = 0; tick < 0.2 / DT; tick++) {
    tickRange(world);
    bursts += lmgTriggers(world);
  }
  assert.equal(bursts, 1);
});

test('lmg: range and night limit', () => {
  function fireAt(world: World, distance: number) {
    world.enemies = [];
    const dummy = spawn(world, 'sipahi', { x: world.p.pos.x + distance, y: world.p.pos.y }, 0, false);
    fireWeapons(world);
    return dummy;
  }

  const near = lmgRange();
  const closeDummy = fireAt(near, 301);
  assert.equal(lmgTriggers(near), 1);
  const round = near.shots[0]!;
  assert.equal(round.life, 300 / WEAPONS.lmg.speed);
  // Align a target at the same distance with one ray to isolate projectile reach from ring phase.
  const flightTime = 301 / Math.hypot(round.vel.x, round.vel.y);
  closeDummy.pos = { x: near.p.pos.x + round.vel.x * flightTime, y: near.p.pos.y + round.vel.y * flightTime };
  for (let tick = 0; tick < 30 && near.shots.length; tick++) updateShots(near);
  assert.ok(closeDummy.hp < closeDummy.maxHp);

  const outer = lmgRange();
  const distantDummy = fireAt(outer, 359);
  assert.equal(lmgTriggers(outer), 1);
  for (let tick = 0; tick < 30 && outer.shots.length; tick++) updateShots(outer);
  assert.equal(distantDummy.hp, distantDummy.maxHp);
  const outside = lmgRange();
  fireAt(outside, 360);
  assert.equal(lmgTriggers(outside), 0);

  for (const [distance, expected] of [[251, 1], [299, 1], [300, 0]] as const) {
    const night = createWorld(missionById(5), 1999, { weapons: ['lmg'], passives: [], saathi: [] });
    night.p.weapons.insas = 0;
    night.p.weapons.lmg = 1;
    night.goal.flare = 0;
    fireAt(night, distance);
    assert.equal(lmgTriggers(night), expected, `night target at ${distance} px`);
  }
});

test('lmg: the ring turns between bursts', () => {
  const world = lmgRange();
  const rings: number[][] = [];
  for (let tick = 0; tick < 4 / DT && rings.length < 2; tick++) {
    tickRange(world);
    if (lmgTriggers(world) > 0) rings.push(world.shots.map(({ vel }) => Math.atan2(vel.y, vel.x)));
  }
  assert.equal(rings.length, 2);
  const [first, second] = rings;
  const direction = second?.[0];
  assert.ok(first?.length && direction !== undefined);
  assert.ok(first.every((angle) => Math.abs(1 - Math.cos(direction - angle)) > 1e-9), 'a new angle is not a reordering of the same ring');
});

test('lmg: rate changes', () => {
  function bursts(powers: Partial<Pick<World['p'], 'gussa' | 'goli' | 'carrying'>>): number {
    const world = lmgRange();
    Object.assign(world.p, powers);
    let count = 0;
    for (let tick = 0; tick < 10 / DT; tick++) {
      tickRange(world);
      count += lmgTriggers(world);
    }
    return count;
  }

  const normal = bursts({});
  assert.equal(normal, 7);
  // Sustain the powers for all ten seconds to test rate independently of pickup duration.
  const cases = [[bursts({ gussa: 11 }), 2], [bursts({ goli: 11 }), 1.5], [bursts({ carrying: 1 }), 0.5]] as const;
  for (const [count, rate] of cases) {
    assert.ok(Math.abs(count - normal * rate) <= 1, `rate ${rate}, Count: ${count}`);
  }

  function damageOfOneHit(gussa: number): number {
    const world = lmgRange();
    const dummy = world.enemies[0]!;
    world.enemies = [dummy];
    world.p.gussa = gussa;
    fireWeapons(world);
    const shot = world.shots[0]!;
    const time = 70 / Math.hypot(shot.vel.x, shot.vel.y);
    dummy.pos = { x: world.p.pos.x + shot.vel.x * time, y: world.p.pos.y + shot.vel.y * time };
    world.shots = [shot];
    for (let tick = 0; tick < 10 && world.shots.length; tick++) updateShots(world);
    return dummy.maxHp - dummy.hp;
  }
  const damage = damageOfOneHit(0);
  assert.equal(damage, 6);
  assert.equal(damageOfOneHit(1), damage * 2);
});

test('lmg: card text shows the change', () => {
  const world = makeRange();
  const first = describe({ kind: 'weapon', id: 'lmg', toLevel: 1 }, world);
  assert.equal(first.textKey, 'card.lmg');
  assert.deepEqual(first.tag, { kind: 'new' });

  world.p.weapons.lmg = 7;
  const upgrade = describe({ kind: 'weapon', id: 'lmg', toLevel: 8 }, world);
  assert.deepEqual(upgrade.numbers, [
    { key: 'card.num.damage', from: 14, to: 15 },
    { key: 'card.num.wait', from: 0.94, to: 0.85, unit: 's' },
    { key: 'card.num.count', from: 13, to: 14 },
  ]);
});

test('lmg: damage is counted under its name', () => {
  const world = lmgRange(8);
  let damage = 0;
  for (let tick = 0; tick < 10 / DT; tick++) {
    // The fixture restores dummy health before each tick, leaving only this tick's damage.
    tickRange(world);
    for (const dummy of world.enemies) damage += dummy.maxHp - dummy.hp;
  }
  assert.ok(damage > 0);
  assert.equal(world.stats.byWeapon.lmg, damage);
  assert.equal(world.stats.damageDealt, damage);
});

test('lmg: seconds to kill match', () => {
  // The nominal single-target estimate assumes one round from each ring hits.
  for (const [level, enemy, expected] of [[1, 'sipahi', 3], [8, 'bhaari', 4]] as const) {
    const row = WEAPONS.lmg.levels[level - 1];
    assert.ok(row);
    const damagePerSecond = row.damage / row.cooldown;
    const seconds = ENEMIES[enemy].hp / damagePerSecond;
    assert.equal(Math.round(seconds * 10) / 10, expected, `level ${level} against ${enemy}`);
  }
});
