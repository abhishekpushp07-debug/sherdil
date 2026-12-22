import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { DT, WEAPONS } from '../../src/core/data/arsenal.ts';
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
