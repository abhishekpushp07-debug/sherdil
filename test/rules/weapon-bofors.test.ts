import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { describe } from '../../src/app/cards.ts';
import { fireWeapons, updateBlasts } from '../../src/core/combat.ts';
import { DT, VIEW, WEAPONS } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { World } from '../../src/core/types.ts';
import { makeRange, tickRange } from '../../tools/range.ts';

test('bofors: levels match design', () => {
  const text = readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8');
  const design = JSON.parse(text) as { weapons: { id: string; levels: unknown[] }[] };
  const bofors = design.weapons.find(({ id }) => id === 'bofors');
  assert.ok(bofors);
  assert.equal(bofors.levels.length, 8);
  assert.deepEqual(WEAPONS.bofors.levels, bofors.levels);
});

function boforsRange(level = 1): World {
  const world = makeRange();
  world.p.weapons.insas = 0;
  world.p.weapons.bofors = level;
  return world;
}

function boforsTriggers(world: World): number {
  return world.events.filter((event) => event.type === 'fire' && event.weapon === 'bofors').length;
}

test('bofors: level 1 pattern', () => {
  const world = boforsRange();
  tickRange(world);
  assert.equal(boforsTriggers(world), 1);
  assert.equal(world.shots.length, 0);
  assert.equal(world.blasts.length, 6);
  for (const [i, blast] of world.blasts.entries()) {
    assert.equal(blast.tag, 'bofors');
    assert.equal(blast.side, 'us');
    assert.equal(blast.r, 120);
    assert.equal(blast.damage, 95);
    assert.ok(Math.abs(blast.total - (1.6 + i * 0.1)) < 1e-9);
    assert.equal(blast.fuse, blast.total - DT);
  }
});

test('bofors: level 8 pattern', () => {
  const world = boforsRange(8);
  tickRange(world);
  assert.equal(boforsTriggers(world), 1);
  assert.equal(world.blasts.length, 14);
  for (const { r, damage, tag } of world.blasts) {
    assert.equal(r, 160);
    assert.equal(damage, 250);
    assert.equal(tag, 'bofors');
  }
});

test('bofors: waits with no target', () => {
  const world = boforsRange();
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
    triggers += boforsTriggers(world);
  }
  assert.equal(triggers, 1);
  assert.equal(world.blasts.length, 6);
});

test('bofors: range and night limit', () => {
  const day = boforsRange();
  day.p.pos.x = 100;
  const night = createWorld(missionById(5), 1999, { weapons: ['bofors'], passives: [], saathi: [] });
  night.p.weapons.insas = 0;
  night.p.weapons.bofors = 1;
  night.goal.flare = 0;

  for (const [world, limit, beyond] of [[day, 760, 761], [night, 250, 300]] as const) {
    const { x, y } = world.p.pos;
    world.enemies = [];
    const outside = spawn(world, 'sipahi', { x: x + beyond, y }, 0, false);
    outside.hp = outside.maxHp = 1000;
    // Test acquisition without enemy movement, waves or flares.
    for (let tick = 0; tick < 2 / DT; tick++) {
      fireWeapons(world);
      updateBlasts(world);
    }
    assert.equal(boforsTriggers(world), 0);
    assert.equal(outside.hp, outside.maxHp);

    outside.pos.x = x + limit;
    world.p.cd.bofors = 0;
    fireWeapons(world);
    assert.equal(boforsTriggers(world), 0, 'the target must be strictly inside the limit');

    outside.pos.x = x + beyond;
    const inside = spawn(world, 'sipahi', { x: x + limit - 1, y }, 0, false);
    inside.hp = inside.maxHp = 1000;
    world.p.cd.bofors = 0;
    fireWeapons(world);
    assert.equal(boforsTriggers(world), 1);
    world.blasts.length = 1;
    for (let tick = 0; tick < 60 && world.blasts.length > 0; tick++) updateBlasts(world);
    assert.equal(inside.maxHp - inside.hp, 95);
    assert.equal(outside.maxHp - outside.hp, 95, 'splash can reach an unselected dummy');
  }
});

test('bofors: even shells land on enemies', () => {
  const world = boforsRange(8);
  world.enemies.length = 1;
  const target = { ...world.enemies[0]!.pos };
  tickRange(world);
  assert.equal(boforsTriggers(world), 1);
  assert.equal(world.blasts.length, 14);

  let distantUntargeted = 0;
  for (const [i, { pos }] of world.blasts.entries()) {
    const distance = Math.hypot(pos.x - target.x, pos.y - target.y);
    if (i % 2 === 0) {
      assert.ok(Math.abs(pos.x - target.x) <= 50 && Math.abs(pos.y - target.y) <= 50);
      assert.ok(distance <= 71);
    } else {
      assert.ok(Math.abs(pos.x - world.p.pos.x) <= VIEW.w / 2 + 50);
      assert.ok(Math.abs(pos.y - world.p.pos.y) <= VIEW.h / 2 + 50);
      if (distance > 71) distantUntargeted++;
    }
  }
  assert.ok(distantUntargeted > 0, 'at least one odd-index shell lands away from the only enemy');
});

test('bofors: rate changes', () => {
  const cases = [
    [{}, 1, 1], [{ gussa: 30 }, 2, 2], [{ goli: 30 }, 1.5, 2], [{ carrying: 1 }, 0.5, 1],
  ] as const;
  for (const [powers, rate, tenSecondCount] of cases) {
    const world = boforsRange(8);
    Object.assign(world.p, powers);
    const fired: number[] = [];
    // Count the first ten seconds and keep sampling until the cooldown has run once.
    while (world.tick < 26 / DT && (world.tick < 10 / DT || fired.length < 2)) {
      tickRange(world);
      if (boforsTriggers(world) > 0) fired.push(world.tick);
    }
    const count = fired.filter((tick) => tick <= 10 / DT).length;
    assert.equal(count, tenSecondCount, `rate ${rate}`);
    const [first, second] = fired;
    assert.ok(first !== undefined && second !== undefined, `second trigger at rate ${rate}`);
    const interval = (second - first) * DT;
    const expected = 12.5 / rate;
    assert.ok(interval >= expected - 1e-9 && interval <= expected + DT + 1e-9, `cooldown at rate ${rate}: ${interval}s`);
  }

  function damageOfOneHit(gussa: number): number {
    const world = boforsRange();
    world.enemies.length = 1;
    world.p.gussa = gussa;
    fireWeapons(world);
    assert.equal(world.blasts.length, 6);
    world.blasts.length = 1;
    world.p.gussa = 0;
    for (let tick = 0; tick < 60 && world.blasts.length > 0; tick++) updateBlasts(world);
    const dummy = world.enemies[0]!;
    return dummy.maxHp - dummy.hp;
  }
  const damage = damageOfOneHit(0);
  assert.equal(damage, 95);
  assert.equal(damageOfOneHit(1), damage * 2);
});

test('bofors: card text shows the change', () => {
  const world = makeRange();
  const first = describe({ kind: 'weapon', id: 'bofors', toLevel: 1 }, world);
  assert.equal(first.textKey, 'card.bofors');
  assert.deepEqual(first.tag, { kind: 'new' });

  world.p.weapons.bofors = 7;
  const upgrade = describe({ kind: 'weapon', id: 'bofors', toLevel: 8 }, world);
  assert.deepEqual(upgrade.numbers, [
    { key: 'card.num.damage', from: 228, to: 250 },
    { key: 'card.num.wait', from: 13.71, to: 12.5, unit: 's' },
    { key: 'card.num.count', from: 13, to: 14 },
    { key: 'card.num.area', from: 154, to: 160 },
  ]);
});

test('bofors: damage is counted under its name', () => {
  const world = boforsRange(8);
  let damage = 0;
  for (let tick = 0; tick < 10 / DT; tick++) {
    // The range restores dummy health before each step, isolating each tick's impacts.
    tickRange(world);
    for (const dummy of world.enemies) damage += dummy.maxHp - dummy.hp;
  }
  assert.ok(damage > 0);
  assert.equal(world.stats.byWeapon.bofors, damage);
  assert.equal(world.stats.damageDealt, damage);
});

test('bofors: seconds to kill match', () => {
  // The nominal design estimate uses one shell hit per trigger and excludes fuse time.
  for (const [level, enemy, expected] of [[1, 'sipahi', 2.7], [8, 'bhaari', 3.5]] as const) {
    const row = WEAPONS.bofors.levels[level - 1];
    assert.ok(row);
    const seconds = ENEMIES[enemy].hp / (row.damage / row.cooldown);
    assert.equal(Math.round(seconds * 10) / 10, expected, `level ${level} against ${enemy}`);
  }
});
