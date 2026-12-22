import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { botMove } from '../../src/core/bot.ts';
import { hurtEnemy } from '../../src/core/combat.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { expectedLoadout, MISSIONS, missionById } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { spawn, updateEnemies } from '../../src/core/foes.ts';
import { dist } from '../../src/core/geom.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { EnemyDef, Vec, World } from '../../src/core/types.ts';

const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
  enemies: EnemyDef[];
  hpTable: { id: number; rows: { kind: string; hp: number[] }[] }[];
};

test('bhaari: numbers match design', () => {
  const published = design.enemies.find((enemy) => enemy.kind === 'bhaari');
  assert.ok(published);
  const { hp, speed, radius, touch, xp, attack } = ENEMIES.bhaari;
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

test('bhaari: health on arrival', () => {
  const w = fresh(10);
  const base = ENEMIES.bhaari.hp;
  for (const [tick, hp] of [
    [0, Math.round(base * w.m.scale.hp)],
    [1, base],
    [Math.round(120 / DT), Math.round(base * (1 + w.m.scale.growth * 2))],
  ] as const) {
    w.tick = tick;
    const e = spawn(w, 'bhaari', w.p.pos, 0, false);
    assert.equal(e.hp, hp, `health at tick ${tick}`);
    assert.equal(e.maxHp, hp, `maximum health at tick ${tick}`);
  }
});

test('bhaari: brain one', () => {
  const w = fresh();
  const start = { x: w.p.pos.x + 400, y: w.p.pos.y };
  const e = spawn(w, 'bhaari', start, 0, false);
  for (let i = 0; i < 1 / DT; i++) updateEnemies(w);

  assert.ok(Math.abs(dist(e.pos, w.p.pos) - (400 - ENEMIES.bhaari.speed)) < 1e-8);
  assert.equal(e.pos.y, start.y);
});

test('bhaari: brain two', () => {
  const w = fresh();
  spawn(w, 'bhaari', w.p.pos, 0, false);
  const hits: number[] = [];
  for (let tick = 1; tick <= 3 / DT; tick++) {
    const previousHp = w.p.hp;
    updateEnemies(w);
    if (w.p.hp < previousHp) hits.push(tick);
  }

  assert.equal(hits.length, 5);
  assert.equal(hits[0], 1);
  assert.ok(hits.slice(1).every((tick, i) => (tick - hits[i]!) * DT >= 0.6), hits.join(', '));
  assert.equal(w.stats.hurtBy.touch, 5 * ENEMIES.bhaari.touch * w.m.scale.dmg);
});

test('bhaari: brain three', () => {
  const w = fresh(6);
  const { x, y } = w.p.pos;
  const far = { x: x + 180, y: y + 240 };
  const near = { x: x + 100, y };
  const marching = spawn(w, 'bhaari', far, 0, false);
  const pursuing = spawn(w, 'bhaari', near, 0, false);
  updateEnemies(w);

  assert.equal(marching.pos.x, far.x);
  assert.ok(marching.pos.y > far.y);
  assert.equal(pursuing.pos.y, near.y);
  assert.ok(pursuing.pos.x < near.x);
});

test('bhaari: falls and is counted', () => {
  for (const mission of [1, 6]) {
    const w = fresh(mission);
    const pos = { x: w.p.pos.x + 60, y: w.p.pos.y };
    const enemy = spawn(w, 'bhaari', pos, 0, false);
    const damage = enemy.hp;
    hurtEnemy(w, enemy, damage);
    hurtEnemy(w, enemy, damage);

    assert.equal(enemy.hp, 0);
    assert.equal(w.stats.kills, 1);
    assert.equal(w.stats.byKind.bhaari, 1);
    assert.deepEqual(w.pickups.filter(({ kind }) => kind === 'josh'), mission === 1 ? [{ kind: 'josh', pos, value: 5 }] : []);
    assert.equal(w.p.xp, mission === 6 ? 5 : 0);
    assert.equal(w.stats.joshCollected, mission === 6 ? 5 : 0);
  }
});

function assertInMap(w: World, { x, y }: Vec): void {
  assert.ok(x >= 0 && x <= w.m.size.w && y >= 0 && y <= w.m.size.h, `outside map at (${x}, ${y})`);
}

test('bhaari: obstacles', () => {
  const w = fresh();
  const { x, y } = w.p.pos;
  const start = { x: x - 200, y };
  const rock = { kind: 'rock', pos: { x: x - 100, y }, r: 30 } as const;
  w.m = { ...w.m, obstacles: [rock] };
  const walker = spawn(w, 'bhaari', start, 0, false);

  const clearance = rock.r + ENEMIES.bhaari.radius;
  for (let i = 0; i < 3 / DT; i++) {
    updateEnemies(w);
    assertInMap(w, walker.pos);
    assert.ok(dist(rock.pos, walker.pos) >= clearance - 1e-8);
  }
  assert.ok(Math.abs(walker.pos.x - (rock.pos.x - clearance)) < 1e-8);
  assert.equal(walker.pos.y, y);

  const wired = fresh();
  wired.m = { ...wired.m, obstacles: [{ kind: 'wire', pos: start, r: 100 }] };
  const slowed = spawn(wired, 'bhaari', start, 0, false);
  for (let i = 0; i < 1 / DT; i++) {
    updateEnemies(wired);
    assertInMap(wired, slowed.pos);
  }
  assert.ok(Math.abs(dist(start, slowed.pos) - ENEMIES.bhaari.speed / 2) < 1e-8);
});

test('bhaari: crowd', () => {
  const w = fresh();
  const { x, y } = w.p.pos;
  const crowd = Array.from({ length: 20 }, (_, i) => {
    const angle = i * 2 * Math.PI / 20;
    return spawn(w, 'bhaari', { x: x + 300 + 6 * Math.cos(angle), y: y + 6 * Math.sin(angle) }, 0, false);
  });

  for (let i = 0; i < 2 / DT; i++) {
    updateEnemies(w);
    for (const e of crowd) assertInMap(w, e.pos);
  }
  assert.equal(w.enemies.length, crowd.length);
  for (const [i, e] of crowd.entries()) {
    for (const other of crowd.slice(i + 1)) {
      assert.ok(dist(e.pos, other.pos) >= ENEMIES.bhaari.radius, `overlap between ${e.id} and ${other.id}`);
    }
  }
});

test('bhaari: appears in the right missions', () => {
  const appearances = MISSIONS
    .filter((mission) => mission.waves.some(({ kind }) => kind === 'bhaari') || mission.placed.some(({ kind }) => kind === 'bhaari'))
    .map(({ id }) => id);
  assert.deepEqual(appearances, [3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20]);
});

test('bhaari: the bot reacts', () => {
  const w = fresh();
  spawn(w, 'bhaari', { x: w.p.pos.x + 60, y: w.p.pos.y }, 0, false);
  assert.ok(botMove(w).x < 0);
});

test('bhaari: name is short', () => {
  const names = STRINGS['enemy.bhaari'];
  assert.ok(names);
  assert.equal(names.length, 3);
  for (const name of names) assert.ok(name.length > 0 && [...name].length <= 16, name);
});

test('bhaari: health table', () => {
  for (const id of [3, 20]) {
    const w = fresh(id);
    const published = design.hpTable.find((row) => row.id === id)?.rows.find((row) => row.kind === 'bhaari');
    assert.ok(published, `missing Bhaari Wala health table for mission ${id}`);

    const arrivals = Array.from({ length: 7 }, (_, minute) => {
      // The wave table's minute zero is the first arrival, not a placed enemy.
      w.tick = Math.max(1, Math.round((60 * minute) / DT));
      return spawn(w, 'bhaari', w.p.pos, 0, false).hp;
    });
    assert.deepEqual(arrivals, published.hp, `mission ${id}`);
  }
});
