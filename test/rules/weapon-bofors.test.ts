import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { DT, WEAPONS } from '../../src/core/data/arsenal.ts';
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
