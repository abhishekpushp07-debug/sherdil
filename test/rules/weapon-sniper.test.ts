import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { WEAPONS } from '../../src/core/data/arsenal.ts';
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
