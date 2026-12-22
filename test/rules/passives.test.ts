import assert from 'node:assert/strict';
import { test } from 'node:test';
import { addBlast, hurtPlayer, updateBlasts, updateShots } from '../../src/core/combat.ts';
import { expectedLoadout, loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { spawn, updateEnemies } from '../../src/core/foes.ts';
import { applyChoice, rollChoices } from '../../src/core/levelup.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { HurtBy, World } from '../../src/core/types.ts';

const still = { mx: 0, my: 0, pick: -1 };

function fresh() {
  return createWorld(missionById(1), 7, expectedLoadout(1));
}

test('passive jacket levels match the table', () => {
  for (const [level, expected] of [[1, 92], [2, 84], [3, 76], [4, 68], [5, 60]] as const) {
    const world = fresh();
    world.p.passives.jacket = level;
    hurtPlayer(world, 100, 'bullet');
    assert.ok(Math.abs(world.stats.damageTaken - expected) < 1e-9, `jacket level ${level}`);
    assert.ok(Math.abs(world.p.hp - (100 - expected)) < 1e-9, `remaining HP at jacket level ${level}`);
  }
});

test('passive helmet levels match the table', () => {
  const world = fresh();
  for (let level = 1; level <= 5; level++) {
    applyChoice(world, { kind: 'passive', id: 'helmet', toLevel: level });
    assert.equal(world.p.passives.helmet, level);
    assert.equal(world.p.maxHp, 100 + 20 * level);
  }
});

test('passive dawai levels match the table', () => {
  for (let level = 1; level <= 5; level++) {
    const world = fresh();
    world.p.passives.dawai = level;
    world.p.hp = 50;
    for (let tick = 0; tick < 30; tick++) step(world, still);
    assert.equal(world.stats.damageTaken, 0);
    assert.ok(Math.abs(world.p.hp - (50 + 0.4 * level)) <= 0.01, `dawai level ${level}`);
  }
});

test('passive cards stop at level 5', () => {
  const loadout = loadoutFor([8], 14);
  assert.equal(loadout.passives.length, 3);
  const world = createWorld(missionById(1), 7, loadout);
  world.p.passives = { jacket: 5, helmet: 5, dawai: 5 };
  for (let roll = 0; roll < 200; roll++) {
    assert.ok(rollChoices(world).every((choice) => choice.kind !== 'passive'));
  }

  for (const id of loadout.passives) {
    world.p.passives[id] = 4;
    const passives = rollChoices(world).filter((choice) => choice.kind === 'passive');
    assert.deepEqual(passives, [{ kind: 'passive', id, toLevel: 5 }]);
    world.p.passives[id] = 5;
  }
});

test('helmet heals on pick', () => {
  const world = fresh();
  world.p.hp = 40;
  for (const [level, hp, maxHp] of [[1, 60, 120], [2, 80, 140]] as const) {
    world.status = 'choosing';
    world.choices = [{ kind: 'passive', id: 'helmet', toLevel: level }];
    step(world, { ...still, pick: 0 });
    assert.equal(world.status, 'playing');
    assert.equal(world.tick, 0);
    assert.equal(world.p.hp, hp);
    assert.equal(world.p.maxHp, maxHp);
  }
});

function assertJacketCuts(source: HurtBy, damage: number, hit: (world: World) => void): void {
  for (const [level, factor] of [[0, 1], [5, 0.6]] as const) {
    const world = fresh();
    world.m = { ...world.m, obstacles: [] };
    world.p.passives.jacket = level;
    const hp = world.p.hp;
    hit(world);
    const expected = damage * factor;
    assert.equal(world.events.filter(({ type }) => type === 'hurt').length, 1);
    assert.ok(Math.abs(world.stats.damageTaken - expected) < 1e-9, `jacket ${level}`);
    assert.ok(Math.abs(world.stats.hurtBy[source] - expected) < 1e-9, `${source} accounted at jacket ${level}`);
    assert.ok(Math.abs((hp - world.p.hp) - expected) < 1e-9, `health at jacket ${level}`);
  }
}

test('jacket cuts touch', () => {
  assertJacketCuts('touch', 8, (world) => {
    spawn(world, 'sipahi', world.p.pos, 0, false);
    for (let tick = 0; tick < 30 && world.stats.damageTaken === 0; tick++) updateEnemies(world);
  });
});

test('jacket cuts bullet', () => {
  assertJacketCuts('bullet', 20, (world) => {
    const { x, y } = world.p.pos;
    world.shots.push({ side: 'them', pos: { x: x + 20, y }, vel: { x: -600, y: 0 },
      damage: 20, pierce: 0, life: 1, r: 4, hit: [] });
    updateShots(world);
  });
});

test('jacket cuts sniper', () => {
  assertJacketCuts('sniper', 22, (world) => {
    const { x, y } = world.p.pos;
    const enemy = spawn(world, 'sniper', { x: x + 200, y }, Math.PI, false);
    enemy.aimAt = { x, y };
    enemy.aimT = 0.01;
    updateEnemies(world);
    assert.ok(world.events.some((event) => event.type === 'rail' && event.side === 'them'));
  });
});

test('jacket cuts shell', () => {
  assertJacketCuts('shell', 35, (world) => {
    addBlast(world, 'them', world.p.pos, 50, 35, 0.01, 'shell');
    updateBlasts(world);
  });
});

test('jacket cuts rock', () => {
  assertJacketCuts('rock', 22, (world) => {
    const { x, y } = world.p.pos;
    world.shots.push({ side: 'rock', pos: { x, y: y - 20 }, vel: { x: 0, y: 600 },
      damage: 22, pierce: 0, life: 1, r: 4, hit: [] });
    updateShots(world);
  });
});

test('dawai regen is capped', () => {
  const world = fresh();
  applyChoice(world, { kind: 'passive', id: 'helmet', toLevel: 1 });
  world.p.passives.dawai = 5;
  world.p.hp = world.p.maxHp - 0.5;
  for (let tick = 1; tick <= 90; tick++) {
    step(world, still);
    assert.ok(world.p.hp <= world.p.maxHp, `tick ${tick}`);
  }
  assert.equal(world.p.hp, 120);
  assert.equal(world.p.hp, world.p.maxHp);
});

test('unlock: jacket after mission 8', () => {
  const firstSeven = [1, 2, 3, 4, 5, 6, 7];
  assert.deepEqual(loadoutFor(firstSeven, 0).passives, []);
  assert.deepEqual(loadoutFor([...firstSeven, 8], 0).passives, ['jacket']);
});

test('unlock: helmet 10 stars, dawai 14', () => {
  assert.deepEqual(loadoutFor([], 9).passives, []);
  assert.deepEqual(loadoutFor([], 10).passives, ['helmet']);
  assert.deepEqual(loadoutFor([], 13).passives, ['helmet']);
  assert.deepEqual(loadoutFor([], 14).passives, ['helmet', 'dawai']);
});
