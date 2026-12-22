import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { botMove } from '../../src/core/bot.ts';
import { hurtEnemy, updateBlasts } from '../../src/core/combat.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { expectedLoadout, MISSIONS, missionById } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { spawn, updateEnemies } from '../../src/core/foes.ts';
import { dist } from '../../src/core/geom.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { EnemyDef, Vec, World } from '../../src/core/types.ts';

const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
  enemies: EnemyDef[];
  hpTable: { id: number; rows: { kind: string; hp: number[] }[] }[];
};

test('drone: numbers match design', () => {
  const published = design.enemies.find((enemy) => enemy.kind === 'drone');
  assert.ok(published);
  const { hp, speed, radius, touch, xp, attack } = ENEMIES.drone;
  assert.deepEqual({ hp, speed, radius, touch, xp, attack }, {
    hp: published.hp,
    speed: published.speed,
    radius: published.radius,
    touch: published.touch,
    xp: published.xp,
    attack: published.attack,
  });
});

function fresh(id = 1) {
  const mission = missionById(id);
  return createWorld({ ...mission, boxes: [], obstacles: [], placed: [], waves: [] }, 7, expectedLoadout(id));
}

test('drone: health on arrival', () => {
  const w = fresh(10);
  const base = ENEMIES.drone.hp;
  for (const [tick, hp] of [
    [0, Math.round(base * w.m.scale.hp)],
    [1, base],
    [Math.round(120 / DT), Math.round(base * (1 + w.m.scale.growth * 2))],
  ] as const) {
    w.tick = tick;
    const e = spawn(w, 'drone', w.p.pos, 0, false);
    assert.equal(e.hp, hp, `health at tick ${tick}`);
    assert.equal(e.maxHp, hp, `maximum health at tick ${tick}`);
  }
});

function stepsIn(seconds: number): number {
  return Math.round(seconds / DT);
}

test('drone: brain one', () => {
  const w = fresh();
  const start = { x: w.p.pos.x + 300, y: w.p.pos.y };
  const rock = { kind: 'rock', pos: { x: start.x - 70, y: start.y }, r: 30 } as const;
  w.m = { ...w.m, obstacles: [rock] };
  const drone = spawn(w, 'drone', start, 0, false);

  for (let i = 0; i < stepsIn(1); i++) {
    updateEnemies(w);
    assert.equal(drone.pos.y, start.y);
  }
  assert.ok(drone.pos.x < rock.pos.x - rock.r);
  assert.ok(Math.abs(start.x - drone.pos.x - ENEMIES.drone.speed) < 1e-8);
});

test('drone: brain two', () => {
  const w = fresh();
  const pos = { x: w.p.pos.x + 64, y: w.p.pos.y };
  const drone = spawn(w, 'drone', pos, 0, false);
  updateEnemies(w);
  assert.deepEqual(drone.pos, pos);
  assert.deepEqual(w.blasts, [{
    side: 'them', pos, r: 64, damage: 16, fuse: 0.8, total: 0.8, tag: 'drone',
  }]);

  updateBlasts(w);
  for (let i = 1; i < stepsIn(0.8); i++) {
    updateEnemies(w);
    updateBlasts(w);
    assert.deepEqual(drone.pos, pos);
    assert.equal(w.events.length, 0);
  }
  updateEnemies(w);
  updateBlasts(w);
  assert.equal(w.blasts.length, 0);
  assert.equal(w.events.filter(({ type }) => type === 'boom').length, 1);
  assert.equal(w.stats.hurtBy.shell, 16 * w.m.scale.dmg);

  updateEnemies(w);
  assert.equal(w.enemies.length, 0);
  assert.equal(w.stats.kills, 0);
  assert.deepEqual(w.pickups, []);
});

test('drone: brain three', () => {
  const w = fresh();
  const drone = spawn(w, 'drone', { x: w.p.pos.x + 200, y: w.p.pos.y }, 0, false);
  for (let i = 0; i < stepsIn(1); i++) {
    step(w, { mx: 0, my: 0, pick: -1 });
    assert.equal(w.blasts.length, 0);
    assert.ok(w.events.every(({ type }) => type !== 'boom'));
  }
  assert.equal(w.enemies.length, 0);
  assert.equal(w.stats.byKind.drone, 1);
  assert.deepEqual(w.pickups, [{ kind: 'josh', value: 2, pos: drone.pos }]);
});

test('drone: falls and is counted', () => {
  for (const mission of [1, 6]) {
    const w = fresh(mission);
    const pos = { x: w.p.pos.x + 60, y: w.p.pos.y };
    const enemy = spawn(w, 'drone', pos, 0, false);
    const damage = enemy.hp;
    hurtEnemy(w, enemy, damage);
    hurtEnemy(w, enemy, damage);

    assert.equal(enemy.hp, 0);
    assert.equal(w.stats.kills, 1);
    assert.equal(w.stats.byKind.drone, 1);
    assert.deepEqual(w.pickups, mission === 1 ? [{ kind: 'josh', pos, value: 2 }] : []);
    assert.equal(w.p.xp, mission === 6 ? 2 : 0);
    assert.equal(w.stats.joshCollected, mission === 6 ? 2 : 0);
  }
});

function assertInMap(w: World, { x, y }: Vec): void {
  assert.ok(x >= 0 && x <= w.m.size.w && y >= 0 && y <= w.m.size.h, `outside map at (${x}, ${y})`);
}

test('drone: obstacles', () => {
  const clear = fresh();
  const obstructed = fresh();
  const start = { x: clear.p.pos.x + 300, y: clear.p.pos.y };
  obstructed.m = { ...obstructed.m, obstacles: [
    { kind: 'rock', pos: { x: start.x - 85, y: start.y }, r: 25 },
    { kind: 'wire', pos: { x: start.x - 30, y: start.y }, r: 40 },
  ] };
  const reference = spawn(clear, 'drone', start, 0, false);
  const drone = spawn(obstructed, 'drone', start, 0, false);

  for (let i = 0; i < stepsIn(1); i++) {
    updateEnemies(clear);
    updateEnemies(obstructed);
    assert.deepEqual(drone.pos, reference.pos);
    assertInMap(obstructed, drone.pos);
  }
  assert.ok(Math.abs(dist(start, drone.pos) - ENEMIES.drone.speed) < 1e-8);
});

test('drone: crowd', () => {
  const w = fresh();
  w.tick = 1;
  const { x, y } = w.p.pos;
  const crowd = Array.from({ length: 20 }, (_, i) => {
    const angle = i * 2 * Math.PI / 20;
    return spawn(w, 'drone', { x: x + 450 + 6 * Math.cos(angle), y: y + 6 * Math.sin(angle) }, 0, false);
  });

  for (let i = 0; i < 2 / DT; i++) {
    updateEnemies(w);
    for (const e of crowd) assertInMap(w, e.pos);
  }
  assert.equal(w.enemies.length, crowd.length);
  for (const [i, e] of crowd.entries()) {
    for (const other of crowd.slice(i + 1)) {
      assert.ok(dist(e.pos, other.pos) >= ENEMIES.drone.radius, `overlap between ${e.id} and ${other.id}`);
    }
  }
});

test('drone: appears in the right missions', () => {
  const appearances = MISSIONS
    .filter((mission) => mission.waves.some(({ kind }) => kind === 'drone') || mission.placed.some(({ kind }) => kind === 'drone'))
    .map(({ id }) => id);
  assert.deepEqual(appearances, [11, 13, 15, 16, 17, 18, 20]);
});

test('drone: the bot reacts', () => {
  const w = fresh();
  w.p.pos = { x: w.m.size.w / 2, y: w.m.size.h / 2 };
  spawn(w, 'drone', { x: w.p.pos.x + 100, y: w.p.pos.y }, 0, false);
  assert.ok(botMove(w).x < 0);
});

test('drone: name is short', () => {
  const names = STRINGS['enemy.drone'];
  assert.ok(names);
  assert.equal(names.length, 3);
  for (const name of names) assert.ok(name.length > 0 && [...name].length <= 16, name);
});

test('drone: health table', () => {
  for (const id of [11, 20]) {
    const w = fresh(id);
    const published = design.hpTable.find((row) => row.id === id)?.rows.find((row) => row.kind === 'drone');
    assert.ok(published, `missing Drone health table for mission ${id}`);

    const arrivals = Array.from({ length: 7 }, (_, minute) => {
      // The wave table's minute zero is the first arrival, not a placed enemy.
      w.tick = Math.max(1, Math.round((60 * minute) / DT));
      return spawn(w, 'drone', w.p.pos, 0, false).hp;
    });
    assert.deepEqual(arrivals, published.hp, `mission ${id}`);
  }
});
