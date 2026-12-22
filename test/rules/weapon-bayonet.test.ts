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
import type { World } from '../../src/core/types.ts';
import { makeRange, tickRange } from '../../tools/range.ts';

test('bayonet: levels match design', () => {
  const text = readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8');
  const design = JSON.parse(text) as { weapons: { id: string; levels: unknown[] }[] };
  const bayonet = design.weapons.find(({ id }) => id === 'bayonet');
  assert.ok(bayonet);
  assert.equal(bayonet.levels.length, 8);
  assert.deepEqual(WEAPONS.bayonet.levels, bayonet.levels);
});

function bayonetRange(level = 1): World {
  const world = makeRange();
  world.p.weapons.insas = 0;
  world.p.weapons.bayonet = level;
  return world;
}

function placeDummy(world: World, radius: number, angle: number) {
  const pos = { x: world.p.pos.x + radius * Math.cos(angle), y: world.p.pos.y + radius * Math.sin(angle) };
  const dummy = spawn(world, 'sipahi', pos, 0, false);
  dummy.hp = dummy.maxHp = 1000;
  return dummy;
}

function bayonetTriggers(world: World): number {
  return world.events.filter((event) => event.type === 'fire' && event.weapon === 'bayonet').length;
}

function assertPattern(level: number, count: number, radius: number, damage: number): void {
  const world = bayonetRange(level);
  world.enemies = [];
  world.p.orbit = -3.2 * DT;
  // Probe the outside touch boundary (18 px blade + 12 px dummy) at each expected blade and gap.
  const dummies = Array.from({ length: count }, (_, i) => {
    const angle = i * 2 * Math.PI / count;
    return {
      touched: placeDummy(world, radius + 29.75, angle),
      outside: placeDummy(world, radius + 30.25, angle),
      gap: placeDummy(world, radius + 29.75, angle + Math.PI / count),
    };
  });

  step(world, { mx: 0, my: 0, pick: -1 });
  assert.equal(bayonetTriggers(world), 1);
  for (const { touched, outside, gap } of dummies) {
    assert.equal(touched.maxHp - touched.hp, damage);
    assert.equal(outside.hp, outside.maxHp);
    assert.equal(gap.hp, gap.maxHp);
  }
  assert.equal(world.stats.damageDealt, count * damage);
  assert.equal(world.shots.length, 0);
  assert.equal(world.blasts.length, 0);
}

test('bayonet: level 1 pattern', () => {
  assertPattern(1, 2, 58, 8);
});

test('bayonet: level 8 pattern', () => {
  assertPattern(8, 6, 88, 24);
});

test('bayonet: waits with no target', () => {
  const world = bayonetRange();
  world.enemies = [];
  tickRange(world);
  assert.equal(world.p.cd.bayonet, 0.34, 'an empty sweep still uses the normal blade cooldown');
  let contacts = bayonetTriggers(world);
  for (let tick = 1; tick < 1 / DT; tick++) {
    tickRange(world);
    contacts += bayonetTriggers(world);
  }
  assert.equal(contacts, 0);
  assert.ok(Math.abs(world.p.orbit - 3.2) < 1e-9);

  world.p.weapons.bayonet = 0;
  const start = world.p.orbit;
  for (let tick = 0; tick < 1 / DT; tick++) tickRange(world);
  assert.ok(Math.abs(world.p.orbit - start - 3.2) < 1e-9);
});

test('bayonet: range and night limit', () => {
  const day = bayonetRange(8);
  day.enemies = [];
  day.p.orbit = -3.2 * DT;
  const near = placeDummy(day, 89, 0);
  const edge = placeDummy(day, 117, 0);
  const beyond = placeDummy(day, 119, 0);
  fireWeapons(day);
  // 88 px is the center's orbit. The blade and dummy radii add 30 px of reach.
  assert.equal(near.maxHp - near.hp, 24);
  assert.equal(edge.maxHp - edge.hp, 24);
  assert.equal(beyond.hp, beyond.maxHp);

  const night = createWorld(missionById(5), 1999, { weapons: ['bayonet'], passives: [], saathi: [] });
  night.p.weapons.insas = 0;
  night.p.weapons.bayonet = 8;
  night.goal.flare = 0;
  const distant = placeDummy(night, 300, 0);
  for (let tick = 0; tick < 2 / DT; tick++) fireWeapons(night);
  assert.equal(distant.hp, distant.maxHp);
  assert.equal(bayonetTriggers(night), 0);

  // A narrower test-only vision range makes the difference between contact and targeting observable.
  const darkness = night.m.modifiers.night;
  assert.ok(darkness);
  night.m = { ...night.m, modifiers: { ...night.m.modifiers, night: { ...darkness, vision: 60 } } };
  night.p.orbit = -3.2 * DT;
  night.p.cd.bayonet = 0;
  const obscured = placeDummy(night, 88, 0);
  fireWeapons(night);
  assert.equal(obscured.maxHp - obscured.hp, 24);
});

test('bayonet: a blade hurts only what it touches', () => {
  const world = bayonetRange();
  world.enemies = [];
  world.p.orbit = -3.2 * DT;
  const close = placeDummy(world, 58 + 18, 0);
  const far = placeDummy(world, 58 + 60, 0);

  fireWeapons(world);
  assert.equal(bayonetTriggers(world), 1);
  assert.equal(close.maxHp - close.hp, 8);
  assert.equal(far.hp, far.maxHp);
});

test('bayonet: rate changes', () => {
  const cases = [[{}, 1], [{ gussa: 11 }, 2], [{ goli: 11 }, 1.5], [{ carrying: 1 }, 0.5]] as const;
  const ticks = Math.round(10 / DT);
  const cooldown = WEAPONS.bayonet.levels[0]!.cooldown;
  for (const [powers, rate] of cases) {
    const world = bayonetRange();
    world.enemies = [];
    // Keep a stationary dummy within reach at every angle, so each sweep produces a contact event.
    for (let i = 0; i < 12; i++) placeDummy(world, 58, i * Math.PI / 6);
    Object.assign(world.p, powers);
    const fired: number[] = [];
    for (let tick = 1; tick <= ticks; tick++) {
      world.events = [];
      fireWeapons(world);
      if (bayonetTriggers(world) > 0) fired.push(tick);
    }
    // The next trigger can only occur on the first whole tick after its cooldown expires.
    const interval = Math.ceil(cooldown / (DT * rate));
    const count = 1 + Math.floor((ticks - 1) / interval);
    assert.deepEqual(fired, Array.from({ length: count }, (_, i) => 1 + i * interval), `rate ${rate}`);
  }

  function damageOfOneHit(gussa: number): number {
    const world = bayonetRange();
    world.enemies = [];
    world.p.orbit = -3.2 * DT;
    world.p.gussa = gussa;
    const dummy = placeDummy(world, 58, 0);
    fireWeapons(world);
    return dummy.maxHp - dummy.hp;
  }
  const damage = damageOfOneHit(0);
  assert.equal(damage, 8);
  assert.equal(damageOfOneHit(1), damage * 2);
});

test('bayonet: card text shows the change', () => {
  const world = makeRange();
  const first = describe({ kind: 'weapon', id: 'bayonet', toLevel: 1 }, world);
  assert.equal(first.textKey, 'card.bayonet');
  assert.deepEqual(first.tag, { kind: 'new' });

  world.p.weapons.bayonet = 7;
  const upgrade = describe({ kind: 'weapon', id: 'bayonet', toLevel: 8 }, world);
  assert.deepEqual(upgrade.numbers, [
    { key: 'card.num.damage', from: 22, to: 24 },
    { key: 'card.num.wait', from: 0.25, to: 0.24, unit: 's' },
    { key: 'card.num.count', from: 5, to: 6 },
    { key: 'card.num.area', from: 84, to: 88 },
  ]);
});

test('bayonet: damage is counted under its name', () => {
  const world = bayonetRange(8);
  let damage = 0;
  for (let tick = 0; tick < 10 / DT; tick++) {
    // The range restores dummy health before each step, isolating each tick's contacts.
    tickRange(world);
    for (const dummy of world.enemies) damage += dummy.maxHp - dummy.hp;
  }
  assert.ok(damage > 0);
  assert.equal(world.stats.byWeapon.bayonet, damage);
  assert.equal(world.stats.damageDealt, damage);
});

test('bayonet: seconds to kill match', () => {
  // The design estimate assumes one contact per sweep against base HP.
  for (const [level, enemy, expected] of [[1, 'sipahi', 0.5], [8, 'bhaari', 0.7]] as const) {
    const row = WEAPONS.bayonet.levels[level - 1];
    assert.ok(row);
    const seconds = ENEMIES[enemy].hp / (row.damage / row.cooldown);
    assert.equal(Math.round(seconds * 10) / 10, expected, `level ${level} against ${enemy}`);
  }
});
