import assert from 'node:assert/strict';
import { test } from 'node:test';
import { addBlast, updateBlasts, updateSaathi, updateShots } from '../../src/core/combat.ts';
import { SAATHI_ORDER, SAATHI_SLOTS } from '../../src/core/data/arsenal.ts';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { applyChoice, rollChoices } from '../../src/core/levelup.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { SaathiKind, World } from '../../src/core/types.ts';

function fresh(saathi: readonly SaathiKind[] = SAATHI_ORDER): World {
  const loadout = loadoutFor([1, 2, 3, 8], 14);
  return createWorld(missionById(1), 7, { ...loadout, saathi });
}

function offeredSaathi(world: World) {
  for (let roll = 0; roll < 500; roll++) {
    const choice = rollChoices(world).find((card) => card.kind === 'saathi');
    if (choice) return choice;
  }
  assert.fail(`No saathi card in 500 rolls with ${world.saathi.length} already present`);
}

test('squad join order', () => {
  const world = fresh();
  for (const kind of SAATHI_ORDER) {
    const choice = offeredSaathi(world);
    assert.equal(choice.add, kind);
    applyChoice(world, choice);
  }
  assert.deepEqual(world.saathi.map(({ kind }) => kind), SAATHI_ORDER);
});

test('squad offers only unlocked kinds', () => {
  const world = fresh(['rifle']);
  const first = offeredSaathi(world);
  assert.equal(first.add, 'rifle');
  applyChoice(world, first);
  const noSquad = fresh([]);
  let sawUpgrade = false;
  for (let roll = 0; roll < 300; roll++) {
    for (const choice of rollChoices(world)) {
      if (choice.kind !== 'saathi') continue;
      assert.equal(choice.add, null);
      sawUpgrade = true;
    }
    assert.ok(rollChoices(noSquad).every((choice) => choice.kind !== 'saathi'));
  }
  assert.ok(sawUpgrade, 'a one-member squad can still upgrade');
  assert.deepEqual(world.saathi.map(({ kind }) => kind), ['rifle']);
});

function slotGap(world: World, index: number): number {
  const slot = SAATHI_SLOTS[index]!;
  const { pos } = world.saathi[index]!;
  return Math.hypot(pos.x - world.p.pos.x - slot.x, pos.y - world.p.pos.y - slot.y);
}

test('squad slots', () => {
  const world = fresh();
  for (const kind of SAATHI_ORDER) world.saathi.push({ kind, pos: { ...world.p.pos }, cd: 0 });
  for (let tick = 0; tick < 30; tick++) updateSaathi(world);

  assert.equal(world.saathi.length, 4);
  for (let index = 0; index < world.saathi.length; index++) {
    assert.ok(slotGap(world, index) <= 2, `slot ${index + 1}`);
  }
  const positions = new Set(world.saathi.map(({ pos: { x, y } }) => `${x},${y}`));
  assert.equal(positions.size, world.saathi.length);
});

test('squad catches up', () => {
  const world = fresh(['rifle']);
  const start = { x: world.p.pos.x + SAATHI_SLOTS[0].x + 240, y: world.p.pos.y + SAATHI_SLOTS[0].y + 320 };
  world.saathi.push({ kind: 'rifle', pos: start, cd: 0 });
  let previous = slotGap(world, 0);
  assert.equal(previous, 400);

  for (let tick = 1; tick <= 90; tick++) {
    updateSaathi(world);
    const gap = slotGap(world, 0);
    assert.ok(gap <= previous + 1e-9, `gap grew on tick ${tick}`);
    previous = gap;
  }
  assert.ok(previous <= 2);
});

function isolatedSaathi(): World {
  const world = fresh(['rifle']);
  world.saathi.push({ kind: 'rifle', pos: { x: world.p.pos.x + 300, y: world.p.pos.y }, cd: 0 });
  return world;
}

test('squad unhurt by blasts', () => {
  const world = isolatedSaathi();
  const before = structuredClone(world.saathi);
  const hp = world.p.hp;
  const { pos } = world.saathi[0]!;
  addBlast(world, 'them', pos, 70, 25, 0.01, 'shell');
  updateBlasts(world);
  assert.equal(world.blasts.length, 0);
  assert.deepEqual(world.events, [{ type: 'boom', pos, r: 70, tag: 'shell' }]);
  assert.deepEqual(world.saathi, before);
  assert.equal(world.p.hp, hp);
});

test('squad unhurt by shots', () => {
  const world = isolatedSaathi();
  world.m = { ...world.m, obstacles: [] };
  const before = structuredClone(world.saathi);
  const { pos: { x, y } } = world.saathi[0]!;
  world.shots.push(
    { side: 'them', pos: { x: x - 20, y }, vel: { x: 600, y: 0 }, damage: 20, pierce: 0, r: 4, life: 1, hit: [] },
    { side: 'rock', pos: { x, y: y - 20 }, vel: { x: 0, y: 600 }, damage: 22, pierce: 0, r: 8, life: 1, hit: [] },
  );
  updateShots(world);
  assert.deepEqual(world.shots.map(({ side, pos, hit }) => ({ side, pos, hit })), [
    { side: 'them', pos: { x, y }, hit: [] }, { side: 'rock', pos: { x, y }, hit: [] },
  ]);
  assert.deepEqual(world.saathi, before);
  assert.equal(world.stats.damageTaken, 0);
});

test('squad level scales by a quarter', () => {
  for (const [level, damage] of [[1, 10], [3, 15], [5, 20]] as const) {
    const world = fresh(['rifle']);
    applyChoice(world, { kind: 'saathi', add: 'rifle', toLevel: 1 });
    world.saathiLevel = level;
    spawn(world, 'bhaari', { x: world.p.pos.x + 120, y: world.p.pos.y }, Math.PI, false);
    updateSaathi(world);
    assert.equal(world.shots.length, 1);
    assert.equal(world.shots[0]?.damage, damage, `squad level ${level}`);
  }
});

test('squad level capped at 5', () => {
  const world = fresh();
  for (const add of SAATHI_ORDER) applyChoice(world, { kind: 'saathi', add, toLevel: 1 });
  const applied: number[] = [];
  for (let roll = 0; roll < 300; roll++) {
    const upgrade = rollChoices(world).find((choice) => choice.kind === 'saathi');
    if (!upgrade) continue;
    assert.equal(upgrade.add, null);
    applied.push(upgrade.toLevel);
    applyChoice(world, upgrade);
  }
  assert.deepEqual(applied, [2, 3, 4, 5]);
  assert.equal(world.saathiLevel, 5);
  assert.equal(world.saathi.length, 4);
  for (let roll = 0; roll < 300; roll++) {
    assert.ok(rollChoices(world).every((choice) => choice.kind !== 'saathi'));
  }
});

test('squad card flow', () => {
  const world = fresh(['rifle', 'marksman']);
  for (const [add, members, level] of [['rifle', 1, 1], ['marksman', 2, 1], [null, 2, 2]] as const) {
    const choice = offeredSaathi(world);
    assert.equal(choice.add, add);
    assert.equal(choice.toLevel, level);
    world.choices = [choice];
    world.status = 'choosing';
    step(world, { mx: 0, my: 0, pick: 0 });
    assert.equal(world.status, 'playing');
    assert.equal(world.saathi.length, members);
    assert.equal(world.saathiLevel, level);
  }
  assert.deepEqual(world.saathi.map(({ kind }) => kind), ['rifle', 'marksman']);
});

test('unlock: saathi after missions 4, 5, 9', () => {
  for (const [lastWon, expected] of [
    [3, []], [4, ['rifle']], [5, ['rifle', 'marksman']],
    [8, ['rifle', 'marksman']], [9, ['rifle', 'marksman', 'gunner', 'medic']],
  ] as const) {
    const wins = Array.from({ length: lastWon }, (_, i) => i + 1);
    assert.deepEqual(loadoutFor(wins, 0).saathi, expected, `after mission ${lastWon}`);
  }
});
