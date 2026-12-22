import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { DT, WEAPONS } from '../../src/core/data/arsenal.ts';
import { spawn } from '../../src/core/foes.ts';
import { step } from '../../src/core/sim.ts';
import type { World } from '../../src/core/types.ts';
import { makeRange } from '../../tools/range.ts';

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
