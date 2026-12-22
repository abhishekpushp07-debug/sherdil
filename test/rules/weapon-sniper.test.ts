import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { describe } from '../../src/app/cards.ts';
import { fireWeapons } from '../../src/core/combat.ts';
import { DT, WEAPONS } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { GameEvent, World } from '../../src/core/types.ts';
import { makeRange, tickRange } from '../../tools/range.ts';

test('sniper: levels match design', () => {
  const text = readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8');
  const design = JSON.parse(text) as { weapons: { id: string; levels: unknown[] }[] };
  const sniper = design.weapons.find(({ id }) => id === 'sniper');
  assert.ok(sniper);
  assert.equal(sniper.levels.length, 8);
  assert.deepEqual(WEAPONS.sniper.levels, sniper.levels);
});

function sniperRange(level = 1): World {
  const world = makeRange();
  world.p.weapons.insas = 0;
  world.p.weapons.sniper = level;
  return world;
}

function sniperTriggers(world: World): number {
  return world.events.filter((event) => event.type === 'fire' && event.weapon === 'sniper').length;
}

type Rail = Extract<GameEvent, { type: 'rail' }>;

function rails(world: World): Rail[] {
  return world.events.filter((event): event is Rail => event.type === 'rail' && event.side === 'us');
}

test('sniper: level 1 pattern', () => {
  const world = sniperRange();
  const dummy = world.enemies[0]!;
  const { x, y } = world.p.pos;
  tickRange(world);
  assert.equal(sniperTriggers(world), 1);
  assert.deepEqual(rails(world), [{ type: 'rail', a: { x, y }, b: { x: x + 640, y }, side: 'us' }]);
  assert.equal(world.shots.length, 0);
  assert.equal(dummy.maxHp - dummy.hp, 48);
});

function placeDummy(world: World, dx: number, dy: number, hp = 1000) {
  const pos = { x: world.p.pos.x + dx, y: world.p.pos.y + dy };
  const dummy = spawn(world, 'sipahi', pos, 0, false);
  dummy.hp = dummy.maxHp = hp;
  return dummy;
}

test('sniper: level 8 pattern', () => {
  const world = sniperRange(8);
  world.enemies = [];
  const east = placeDummy(world, 220, 0, 1000);
  const north = placeDummy(world, 0, -160, 800);
  const south = placeDummy(world, 0, 190, 750);
  const west = placeDummy(world, -190, 0, 750);
  const nearest = placeDummy(world, 65, 65, 500);
  world.enemies.reverse();

  step(world, { mx: 0, my: 0, pick: -1 });
  assert.equal(sniperTriggers(world), 1);
  const { x, y } = world.p.pos;
  assert.deepEqual(rails(world).map(({ b }) => b), [
    { x: x + 640, y }, { x, y: y - 640 }, { x, y: y + 640 },
  ]);
  assert.deepEqual([east, north, south, west, nearest].map((dummy) => dummy.maxHp - dummy.hp), [170, 170, 170, 0, 0]);
});

test('sniper: waits with no target', () => {
  const world = sniperRange();
  const [dummy] = world.enemies.splice(0);
  assert.ok(dummy);
  for (let tick = 0; tick < 2 / DT; tick++) {
    tickRange(world);
    assert.equal(world.shots.length, 0);
    assert.equal(world.blasts.length, 0);
    assert.ok(!world.events.some((event) => event.type === 'rail' || event.type === 'fire'));
  }

  world.enemies.push(dummy);
  let lines = 0;
  for (let tick = 0; tick < 0.2 / DT; tick++) {
    tickRange(world);
    lines += rails(world).length;
  }
  assert.equal(lines, 1);
});

test('sniper: range and night limit', () => {
  const day = sniperRange();
  day.p.pos.x = 100;
  const night = createWorld(missionById(5), 1999, { weapons: ['sniper'], passives: [], saathi: [] });
  night.p.weapons.insas = 0;
  night.p.weapons.sniper = 1;
  night.goal.flare = 0;

  for (const [world, limit, beyond] of [[day, 640, 641], [night, 250, 300]] as const) {
    world.enemies = [];
    const outside = placeDummy(world, beyond, 0);
    // Isolate target acquisition from movement, waves and automatic flares.
    for (let tick = 0; tick < 3 / DT; tick++) fireWeapons(world);
    assert.equal(rails(world).length, 0);
    assert.equal(outside.hp, outside.maxHp);

    outside.pos.x = world.p.pos.x + limit;
    world.p.cd.sniper = 0;
    fireWeapons(world);
    assert.equal(rails(world).length, 0, 'the target must be strictly inside the limit');

    outside.pos.x = world.p.pos.x + beyond;
    const inside = placeDummy(world, limit - 1, 0);
    world.p.cd.sniper = 0;
    fireWeapons(world);
    assert.equal(rails(world).length, 1);
    assert.equal(inside.maxHp - inside.hp, 48);
    assert.equal(outside.maxHp - outside.hp, 48, 'a launched rail can also hit this target');
  }
});

test('sniper: the line hurts everything on it', () => {
  const world = sniperRange();
  world.enemies = [];
  const target = placeDummy(world, 70, 0, 1200);
  const behind = [150, 230, 310].map((distance) => placeDummy(world, distance, 0));
  // Sipahi radius is 12 px, with 6 px of allowance at the edge of the line.
  const clipped = placeDummy(world, 220, 17);
  const missed = placeDummy(world, 220, -19);

  step(world, { mx: 0, my: 0, pick: -1 });
  assert.equal(world.tick, 1);
  assert.equal(rails(world).length, 1);
  for (const dummy of [target, ...behind, clipped]) assert.equal(dummy.maxHp - dummy.hp, 48);
  assert.equal(missed.hp, missed.maxHp);
  assert.equal(world.shots.length, 0);
});

test('sniper: rate changes', () => {
  function triggers(powers: Partial<Pick<World['p'], 'gussa' | 'goli' | 'carrying'>>): number {
    const world = sniperRange();
    Object.assign(world.p, powers);
    let count = 0;
    for (let tick = 0; tick < 10 / DT; tick++) {
      tickRange(world);
      count += sniperTriggers(world);
    }
    return count;
  }

  const normal = triggers({});
  assert.equal(normal, 5);
  // Keep each power active throughout this rate measurement.
  const cases = [[triggers({ gussa: 11 }), 2], [triggers({ goli: 11 }), 1.5], [triggers({ carrying: 1 }), 0.5]] as const;
  for (const [count, rate] of cases) {
    assert.ok(Math.abs(count - normal * rate) <= 1, `rate ${rate}, Count: ${count}`);
  }

  function damageOfOneHit(gussa: number): number {
    const world = sniperRange();
    world.enemies.length = 1;
    world.p.gussa = gussa;
    tickRange(world);
    assert.equal(rails(world).length, 1);
    const dummy = world.enemies[0]!;
    return dummy.maxHp - dummy.hp;
  }
  const damage = damageOfOneHit(0);
  assert.equal(damage, 48);
  assert.equal(damageOfOneHit(1), damage * 2);
});

test('sniper: card text shows the change', () => {
  const world = makeRange();
  const first = describe({ kind: 'weapon', id: 'sniper', toLevel: 1 }, world);
  assert.equal(first.textKey, 'card.sniper');
  assert.deepEqual(first.tag, { kind: 'new' });

  world.p.weapons.sniper = 7;
  const upgrade = describe({ kind: 'weapon', id: 'sniper', toLevel: 8 }, world);
  assert.deepEqual(upgrade.numbers, [
    { key: 'card.num.damage', from: 153, to: 170 },
    { key: 'card.num.wait', from: 1.46, to: 1.3, unit: 's' },
  ]);
});

test('sniper: damage is counted under its name', () => {
  const world = sniperRange(8);
  let damage = 0;
  for (let tick = 0; tick < 10 / DT; tick++) {
    // The range resets health before stepping, so every HP difference belongs to this tick.
    tickRange(world);
    for (const dummy of world.enemies) damage += dummy.maxHp - dummy.hp;
  }
  assert.ok(damage > 0);
  assert.equal(world.stats.byWeapon.sniper, damage);
  assert.equal(world.stats.damageDealt, damage);
});

test('sniper: seconds to kill match', () => {
  // The design estimate divides base HP by the sustained rate of one line per target.
  for (const [level, enemy, expected] of [[1, 'sipahi', 0.6], [8, 'bhaari', 0.5]] as const) {
    const row = WEAPONS.sniper.levels[level - 1];
    assert.ok(row);
    const seconds = ENEMIES[enemy].hp / (row.damage / row.cooldown);
    assert.equal(Math.round(seconds * 10) / 10, expected, `level ${level} against ${enemy}`);
  }
});
