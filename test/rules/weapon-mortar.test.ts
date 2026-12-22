import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { describe } from '../../src/app/cards.ts';
import { fireWeapons, updateBlasts } from '../../src/core/combat.ts';
import { DT, WEAPONS } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { World } from '../../src/core/types.ts';
import { makeRange, tickRange } from '../../tools/range.ts';

test('mortar: levels match design', () => {
  const text = readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8');
  const design = JSON.parse(text) as { weapons: { id: string; levels: unknown[] }[] };
  const mortar = design.weapons.find(({ id }) => id === 'mortar');
  assert.ok(mortar);
  assert.equal(mortar.levels.length, 8);
  assert.deepEqual(WEAPONS.mortar.levels, mortar.levels);
});

function mortarRange(level = 1): World {
  const world = makeRange();
  world.p.weapons.insas = 0;
  world.p.weapons.mortar = level;
  return world;
}

function mortarTriggers(world: World): number {
  return world.events.filter((event) => event.type === 'fire' && event.weapon === 'mortar').length;
}

test('mortar: level 1 pattern', () => {
  const world = mortarRange();
  const targets = world.enemies.map(({ pos }) => ({ ...pos }));
  tickRange(world);
  assert.equal(mortarTriggers(world), 1);
  assert.equal(world.shots.length, 0);
  assert.equal(world.blasts.length, 1);
  const { pos, ...blast } = world.blasts[0]!;
  assert.ok(targets.some(({ x, y }) => x === pos.x && y === pos.y));
  assert.deepEqual(blast, { side: 'us', r: 86, damage: 40, fuse: 0.9 - DT, total: 0.9, tag: 'mortar' });
});

test('mortar: level 8 pattern', () => {
  const world = mortarRange(8);
  const targets = world.enemies.map(({ pos }) => ({ ...pos }));
  tickRange(world);
  assert.equal(mortarTriggers(world), 1);
  assert.equal(world.blasts.length, 4);
  for (const { pos, r, damage, tag } of world.blasts) {
    assert.equal(r, 126);
    assert.equal(damage, 125);
    assert.equal(tag, 'mortar');
    assert.ok(targets.some(({ x, y }) => x === pos.x && y === pos.y));
  }
});

test('mortar: waits with no target', () => {
  const world = mortarRange();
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
    triggers += mortarTriggers(world);
  }
  assert.equal(triggers, 1);
  assert.equal(world.blasts.length, 1);
});

test('mortar: range and night limit', () => {
  const day = mortarRange();
  day.p.pos.x = 200;
  const night = createWorld(missionById(5), 1999, { weapons: ['mortar'], passives: [], saathi: [] });
  night.p.weapons.insas = 0;
  night.p.weapons.mortar = 1;
  night.goal.flare = 0;

  for (const [world, limit, beyond] of [[day, 540, 541], [night, 250, 300]] as const) {
    const { x, y } = world.p.pos;
    world.enemies = [];
    const outside = spawn(world, 'sipahi', { x: x + beyond, y }, 0, false);
    outside.hp = outside.maxHp = 1000;
    // Keep the dummy fixed and leave mission waves and flares out of this acquisition check.
    for (let tick = 0; tick < 2 / DT; tick++) {
      fireWeapons(world);
      updateBlasts(world);
    }
    assert.equal(mortarTriggers(world), 0);
    assert.equal(outside.hp, outside.maxHp);

    outside.pos.x = x + limit;
    world.p.cd.mortar = 0;
    fireWeapons(world);
    assert.equal(mortarTriggers(world), 0, 'the target must be strictly inside the limit');

    outside.pos.x = x + beyond;
    const inside = spawn(world, 'sipahi', { x: x + limit - 1, y }, 0, false);
    inside.hp = inside.maxHp = 1000;
    world.p.cd.mortar = 0;
    fireWeapons(world);
    assert.equal(mortarTriggers(world), 1);
    assert.deepEqual(world.blasts[0]?.pos, inside.pos);
    for (let tick = 0; tick < 30 && world.blasts.length > 0; tick++) updateBlasts(world);
    assert.equal(inside.maxHp - inside.hp, 40);
    assert.equal(outside.maxHp - outside.hp, 40, 'splash can reach a target the mortar could not select');
  }
});

test('mortar: shells land 0.15 s apart', () => {
  const world = mortarRange(8);
  tickRange(world);
  const fuses = world.blasts.map(({ total }) => total);
  assert.deepEqual(fuses, [0.9, 1.05, 1.2, 1.35]);

  const landed: number[] = [];
  while (world.tick < 45 && world.blasts.length > 0) {
    tickRange(world);
    for (const event of world.events) {
      if (event.type === 'boom' && event.tag === 'mortar') landed.push(world.tick * DT);
    }
  }
  assert.equal(landed.length, fuses.length);
  for (const [i, fuse] of fuses.entries()) {
    const elapsed = landed[i]!;
    assert.ok(elapsed >= fuse - 1e-9 && elapsed <= fuse + DT + 1e-9, `shell ${i + 1}: ${elapsed} s`);
  }
});

test('mortar: rate changes', () => {
  function triggers(powers: Partial<Pick<World['p'], 'gussa' | 'goli' | 'carrying'>>): number {
    const world = mortarRange();
    Object.assign(world.p, powers);
    let count = 0;
    for (let tick = 0; tick < 10 / DT; tick++) {
      tickRange(world);
      count += mortarTriggers(world);
    }
    return count;
  }

  const normal = triggers({});
  assert.equal(normal, 3);
  // Keep each power active throughout the ten-second rate measurement.
  const cases = [[triggers({ gussa: 11 }), 2], [triggers({ goli: 11 }), 1.5], [triggers({ carrying: 1 }), 0.5]] as const;
  for (const [count, rate] of cases) {
    assert.ok(Math.abs(count - normal * rate) <= 1, `rate ${rate}, Count: ${count}`);
  }

  function damageOfOneHit(gussa: number): number {
    const world = mortarRange();
    world.enemies.length = 1;
    world.p.gussa = gussa;
    fireWeapons(world);
    assert.equal(world.blasts.length, 1);
    world.p.gussa = 0;
    for (let tick = 0; tick < 30 && world.blasts.length > 0; tick++) updateBlasts(world);
    const dummy = world.enemies[0]!;
    return dummy.maxHp - dummy.hp;
  }
  const damage = damageOfOneHit(0);
  assert.equal(damage, 40);
  assert.equal(damageOfOneHit(1), damage * 2);
});

test('mortar: card text shows the change', () => {
  const world = makeRange();
  const first = describe({ kind: 'weapon', id: 'mortar', toLevel: 1 }, world);
  assert.equal(first.textKey, 'card.mortar');
  assert.deepEqual(first.tag, { kind: 'new' });

  world.p.weapons.mortar = 7;
  const upgrade = describe({ kind: 'weapon', id: 'mortar', toLevel: 8 }, world);
  assert.deepEqual(upgrade.numbers, [
    { key: 'card.num.damage', from: 113, to: 125 },
    { key: 'card.num.wait', from: 2.6, to: 2.4, unit: 's' },
    { key: 'card.num.area', from: 120, to: 126 },
  ]);
});

test('mortar: damage is counted under its name', () => {
  const world = mortarRange(8);
  let damage = 0;
  for (let tick = 0; tick < 10 / DT; tick++) {
    // The range restores dummy health before each tick, exposing only this tick's blasts.
    tickRange(world);
    for (const dummy of world.enemies) damage += dummy.maxHp - dummy.hp;
  }
  assert.ok(damage > 0);
  assert.equal(world.stats.byWeapon.mortar, damage);
  assert.equal(world.stats.damageDealt, damage);
});

test('mortar: seconds to kill match', () => {
  // The nominal design estimate uses one shell hit per trigger and ignores the fuse.
  for (const [level, enemy, expected] of [[1, 'sipahi', 1.1], [8, 'bhaari', 1.3]] as const) {
    const row = WEAPONS.mortar.levels[level - 1];
    assert.ok(row);
    const seconds = ENEMIES[enemy].hp / (row.damage / row.cooldown);
    assert.equal(Math.round(seconds * 10) / 10, expected, `level ${level} against ${enemy}`);
  }
});
