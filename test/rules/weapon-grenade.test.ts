import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { DT, WEAPONS } from '../../src/core/data/arsenal.ts';
import { step } from '../../src/core/sim.ts';
import type { World } from '../../src/core/types.ts';
import { makeRange } from '../../tools/range.ts';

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
