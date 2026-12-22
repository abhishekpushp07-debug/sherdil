import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { describe } from '../../src/app/cards.ts';
import { fireWeapons, updateBlasts } from '../../src/core/combat.ts';
import { DT, WEAPONS } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { EnemyKind, World } from '../../src/core/types.ts';
import { makeRange, tickRange } from '../../tools/range.ts';

test('grenade: levels match design', () => {
  const text = readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8');
  const design = JSON.parse(text) as { weapons: { id: string; levels: unknown[] }[] };
  const grenade = design.weapons.find(({ id }) => id === 'grenade');
  assert.ok(grenade);
  assert.equal(grenade.levels.length, 8);
  assert.deepEqual(WEAPONS.grenade.levels, grenade.levels);
});

function grenadeRange(level = 1): World {
  const world = makeRange();
  world.p.weapons.insas = 0;
  world.p.weapons.grenade = level;
  return world;
}

function grenadeTriggers(world: World): number {
  return world.events.filter((event) => event.type === 'fire' && event.weapon === 'grenade').length;
}

test('grenade: level 1 pattern', () => {
  const world = grenadeRange();
  const nearest = { ...world.enemies[0]!.pos };
  world.enemies.reverse();
  step(world, { mx: 0, my: 0, pick: -1 });
  assert.equal(grenadeTriggers(world), 1);
  assert.equal(world.shots.length, 0);
  assert.deepEqual(world.blasts, [{
    side: 'us', pos: nearest, r: 72, damage: 26, fuse: 0.55 - DT, total: 0.55, tag: 'grenade',
  }]);
});

test('grenade: level 8 pattern', () => {
  const world = grenadeRange(8);
  const targets = world.enemies.map(({ pos }) => ({ ...pos }));
  tickRange(world);
  assert.equal(grenadeTriggers(world), 1);
  assert.deepEqual(world.blasts.map(({ r, total }) => [r, total]), [[112, 0.55], [112, 0.67], [112, 0.79]]);
  assert.deepEqual(world.blasts[0]?.pos, targets[0]);
  for (const { pos } of world.blasts) assert.ok(targets.some(({ x, y }) => x === pos.x && y === pos.y));

  const detonations: number[] = [];
  while (world.tick < 30 && world.blasts.length > 0) {
    tickRange(world);
    for (const event of world.events) {
      if (event.type === 'boom' && event.tag === 'grenade') detonations.push(world.tick);
    }
  }
  assert.deepEqual(detonations, [17, 21, 24]);
  assert.equal(world.blasts.length, 0);
});

test('grenade: waits with no target', () => {
  const world = grenadeRange();
  const [dummy] = world.enemies.splice(0);
  assert.ok(dummy);
  for (let tick = 0; tick < 2 / DT; tick++) {
    tickRange(world);
    assert.equal(world.shots.length, 0);
    assert.equal(world.blasts.length, 0);
    assert.ok(!world.events.some((event) => event.type === 'fire' || event.type === 'rail'));
  }

  world.enemies.push(dummy);
  let throws = 0;
  for (let tick = 0; tick < 0.2 / DT; tick++) {
    tickRange(world);
    throws += grenadeTriggers(world);
  }
  assert.equal(throws, 1);
  assert.equal(world.blasts.length, 1);
});

function placeDummy(world: World, dx: number, dy: number) {
  const dummy = spawn(world, 'sipahi', { x: world.p.pos.x + dx, y: world.p.pos.y + dy }, 0, false);
  dummy.hp = dummy.maxHp = 1000;
  return dummy;
}

test('grenade: range and night limit', () => {
  const day = grenadeRange();
  const night = createWorld(missionById(5), 1999, { weapons: ['grenade'], passives: [], saathi: [] });
  night.p.weapons.insas = 0;
  night.p.weapons.grenade = 1;
  night.goal.flare = 0;

  for (const [world, limit, beyond] of [[day, 340, 341], [night, 250, 300]] as const) {
    world.enemies = [];
    const outside = placeDummy(world, beyond, 0);
    // Exercise only throwing and blasts so waves, movement and flares cannot change the shot.
    for (let tick = 0; tick < 3 / DT; tick++) {
      fireWeapons(world);
      updateBlasts(world);
    }
    assert.equal(grenadeTriggers(world), 0);
    assert.equal(outside.hp, outside.maxHp);

    outside.pos.x = world.p.pos.x + limit;
    world.p.cd.grenade = 0;
    fireWeapons(world);
    assert.equal(grenadeTriggers(world), 0, 'the target must be strictly inside the limit');

    outside.pos.x = world.p.pos.x + beyond;
    const inside = placeDummy(world, limit - 1, 0);
    world.p.cd.grenade = 0;
    fireWeapons(world);
    assert.equal(grenadeTriggers(world), 1);
    assert.deepEqual(world.blasts[0]?.pos, inside.pos);
    for (let tick = 0; tick < 30 && world.blasts.length > 0; tick++) updateBlasts(world);
    assert.equal(inside.maxHp - inside.hp, 26);
    assert.equal(outside.maxHp - outside.hp, 26, 'blast damage can reach beyond aimed range');
  }
});

test('grenade: the blast stays where thrown', () => {
  const world = grenadeRange();
  world.enemies = [];
  const target = placeDummy(world, 70, 0);
  const witness = placeDummy(world, 70, 25);
  const mark = { ...target.pos };
  const playerHp = world.p.hp;
  fireWeapons(world);
  assert.equal(grenadeTriggers(world), 1);
  target.pos.x += 200;
  assert.deepEqual(world.blasts[0]?.pos, mark);

  for (let tick = 0; tick < 16; tick++) updateBlasts(world);
  assert.equal(world.blasts.length, 1);
  assert.equal(witness.hp, witness.maxHp);
  updateBlasts(world);
  assert.equal(world.blasts.length, 0);
  assert.deepEqual(world.events.filter((event) => event.type === 'boom'), [{
    type: 'boom', pos: mark, r: 72, tag: 'grenade',
  }]);
  assert.equal(target.hp, target.maxHp);
  assert.equal(witness.maxHp - witness.hp, 26);
  assert.equal(world.p.hp, playerHp, 'the nearby soldier takes no damage from his blast');
});

test('grenade: rate changes', () => {
  function triggers(powers: Partial<Pick<World['p'], 'gussa' | 'goli' | 'carrying'>>): number {
    const world = grenadeRange();
    Object.assign(world.p, powers);
    let count = 0;
    for (let tick = 0; tick < 10 / DT; tick++) {
      tickRange(world);
      count += grenadeTriggers(world);
    }
    return count;
  }

  const normal = triggers({});
  assert.equal(normal, 4);
  // Keep each power active throughout this rate measurement.
  const cases = [[triggers({ gussa: 11 }), 2], [triggers({ goli: 11 }), 1.5], [triggers({ carrying: 1 }), 0.5]] as const;
  for (const [count, rate] of cases) {
    assert.ok(Math.abs(count - normal * rate) <= 1, `rate ${rate}, Count: ${count}`);
  }

  function damageOfOneHit(gussa: number): number {
    const world = grenadeRange();
    world.enemies.length = 1;
    world.p.gussa = gussa;
    fireWeapons(world);
    assert.equal(world.blasts.length, 1);
    for (let tick = 0; tick < 30 && world.blasts.length > 0; tick++) updateBlasts(world);
    const dummy = world.enemies[0]!;
    return dummy.maxHp - dummy.hp;
  }
  const damage = damageOfOneHit(0);
  assert.equal(damage, 26);
  assert.equal(damageOfOneHit(1), damage * 2);
});

test('grenade: card text shows the change', () => {
  const world = makeRange();
  const first = describe({ kind: 'weapon', id: 'grenade', toLevel: 1 }, world);
  assert.equal(first.textKey, 'card.grenade');
  assert.deepEqual(first.tag, { kind: 'new' });

  world.p.weapons.grenade = 7;
  const upgrade = describe({ kind: 'weapon', id: 'grenade', toLevel: 8 }, world);
  assert.deepEqual(upgrade.numbers, [
    { key: 'card.num.damage', from: 76, to: 84 },
    { key: 'card.num.wait', from: 1.64, to: 1.5, unit: 's' },
    { key: 'card.num.area', from: 106, to: 112 },
  ]);
});

test('grenade: damage is counted under its name', () => {
  const world = grenadeRange(8);
  let damage = 0;
  for (let tick = 0; tick < 10 / DT; tick++) {
    // The fixture restores dummy health before each tick, so damage from earlier blasts is excluded.
    tickRange(world);
    for (const dummy of world.enemies) damage += dummy.maxHp - dummy.hp;
  }
  assert.ok(damage > 0);
  assert.equal(world.stats.byWeapon.grenade, damage);
  assert.equal(world.stats.damageDealt, damage);
});

test('grenade: seconds to kill match', () => {
  // The design estimates one blast hit per trigger, before discrete fuse and cooldown timing.
  function estimate(level: number, enemy: EnemyKind): number {
    const row = WEAPONS.grenade.levels[level - 1];
    assert.ok(row);
    return ENEMIES[enemy].hp / (row.damage / row.cooldown);
  }
  const early = estimate(1, 'sipahi');
  const late = estimate(8, 'bhaari');
  assert.equal(late, 1.25);

  // The published values match ties-to-even. JavaScript toFixed rounds this exact tie upward.
  const options = { minimumFractionDigits: 1, maximumFractionDigits: 1, roundingMode: 'halfEven' } as const;
  const table = new Intl.NumberFormat('en', options);
  assert.deepEqual([table.format(early), table.format(late)], ['1.2', '1.2']);
  assert.equal(late.toFixed(1), '1.3');
});
