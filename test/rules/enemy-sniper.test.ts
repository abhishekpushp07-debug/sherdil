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

test('sniper: numbers match design', () => {
  const published = design.enemies.find((enemy) => enemy.kind === 'sniper');
  assert.ok(published);
  const { hp, speed, radius, touch, xp, attack } = ENEMIES.sniper;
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

test('sniper: health on arrival', () => {
  const w = fresh(10);
  const base = ENEMIES.sniper.hp;
  for (const [tick, hp] of [
    [0, Math.round(base * w.m.scale.hp)],
    [1, base],
    [Math.round(120 / DT), Math.round(base * (1 + w.m.scale.growth * 2))],
  ] as const) {
    w.tick = tick;
    const e = spawn(w, 'sniper', w.p.pos, 0, false);
    assert.equal(e.hp, hp, `health at tick ${tick}`);
    assert.equal(e.maxHp, hp, `maximum health at tick ${tick}`);
  }
});

function lockAim(w: World) {
  const shooter = spawn(w, 'sniper', { x: w.p.pos.x + 300, y: w.p.pos.y }, 0, false);
  shooter.cd = 0;
  updateEnemies(w);
  assert.deepEqual(shooter.aimAt, w.p.pos);
  return shooter;
}

test('sniper: brain one', () => {
  const w = fresh();
  const shooter = lockAim(w);
  assert.equal(shooter.aimT, 1.4);
  const ticks = Math.round(1.4 / DT);
  for (let i = 0; i < ticks - 1; i++) updateEnemies(w);
  assert.equal(w.events.length, 0);

  updateEnemies(w);
  assert.deepEqual(w.events.filter(({ type }) => type === 'rail'), [{
    type: 'rail',
    side: 'them',
    a: shooter.pos,
    b: { x: shooter.pos.x - 560, y: shooter.pos.y },
  }]);
  assert.equal(shooter.aimAt, null);
  assert.equal(w.stats.hurtBy.sniper, 22 * w.m.scale.dmg);
});

test('sniper: brain two', () => {
  const w = fresh();
  const shooter = lockAim(w);
  const hp = w.p.hp;
  w.p.pos.y += 60;
  for (let i = 0; i < Math.round(1.4 / DT); i++) updateEnemies(w);

  const rail = w.events.find((event) => event.type === 'rail');
  assert.ok(rail);
  assert.equal(rail.b.y, shooter.pos.y);
  assert.equal(w.p.hp, hp);
});

test('sniper: brain three', () => {
  const w = fresh();
  w.m = { ...w.m, obstacles: [{ kind: 'rock', pos: { x: w.p.pos.x + 150, y: w.p.pos.y }, r: 30 }] };
  lockAim(w);
  const hp = w.p.hp;
  for (let i = 0; i < Math.round(1.4 / DT); i++) updateEnemies(w);
  assert.equal(w.events.filter(({ type }) => type === 'rail').length, 1);
  assert.equal(w.p.hp, hp);
});

test('sniper: falls and is counted', () => {
  for (const mission of [1, 6]) {
    const w = fresh(mission);
    const pos = { x: w.p.pos.x + 60, y: w.p.pos.y };
    const enemy = spawn(w, 'sniper', pos, 0, false);
    const damage = enemy.hp;
    hurtEnemy(w, enemy, damage);
    hurtEnemy(w, enemy, damage);

    assert.equal(enemy.hp, 0);
    assert.equal(w.stats.kills, 1);
    assert.equal(w.stats.byKind.sniper, 1);
    assert.deepEqual(w.pickups, mission === 1 ? [{ kind: 'josh', pos, value: 4 }] : []);
    assert.equal(w.p.xp, mission === 6 ? 4 : 0);
    assert.equal(w.stats.joshCollected, mission === 6 ? 4 : 0);
  }
});

function assertInMap(w: World, { x, y }: Vec): void {
  assert.ok(x >= 0 && x <= w.m.size.w && y >= 0 && y <= w.m.size.h, `outside map at (${x}, ${y})`);
}

test('sniper: obstacles', () => {
  const w = fresh();
  w.tick = 1;
  const { x, y } = w.p.pos;
  const start = { x: x - 500, y };
  const rock = { kind: 'rock', pos: { x: x - 400, y }, r: 30 } as const;
  w.m = { ...w.m, obstacles: [rock] };
  const walker = spawn(w, 'sniper', start, 0, false);

  const clearance = rock.r + ENEMIES.sniper.radius;
  for (let i = 0; i < 3 / DT; i++) {
    updateEnemies(w);
    assertInMap(w, walker.pos);
    assert.ok(dist(rock.pos, walker.pos) >= clearance - 1e-8);
  }
  assert.ok(Math.abs(walker.pos.x - (rock.pos.x - clearance)) < 1e-8);
  assert.equal(walker.pos.y, y);

  const wired = fresh();
  wired.tick = 1;
  wired.m = { ...wired.m, obstacles: [{ kind: 'wire', pos: start, r: 100 }] };
  const slowed = spawn(wired, 'sniper', start, 0, false);
  for (let i = 0; i < 1 / DT; i++) {
    updateEnemies(wired);
    assertInMap(wired, slowed.pos);
  }
  assert.ok(Math.abs(dist(start, slowed.pos) - ENEMIES.sniper.speed / 2) < 1e-8);
});

test('sniper: crowd', () => {
  const w = fresh();
  w.tick = 1;
  const { x, y } = w.p.pos;
  const crowd = Array.from({ length: 20 }, (_, i) => {
    const angle = i * 2 * Math.PI / 20;
    return spawn(w, 'sniper', { x: x + 300 + 6 * Math.cos(angle), y: y + 6 * Math.sin(angle) }, 0, false);
  });

  for (let i = 0; i < 2 / DT; i++) {
    updateEnemies(w);
    for (const e of crowd) assertInMap(w, e.pos);
  }
  assert.equal(w.enemies.length, crowd.length);
  for (const [i, e] of crowd.entries()) {
    for (const other of crowd.slice(i + 1)) {
      assert.ok(dist(e.pos, other.pos) >= ENEMIES.sniper.radius, `overlap between ${e.id} and ${other.id}`);
    }
  }
});

test('sniper: appears in the right missions', () => {
  const appearances = MISSIONS
    .filter((mission) => mission.waves.some(({ kind }) => kind === 'sniper') || mission.placed.some(({ kind }) => kind === 'sniper'))
    .map(({ id }) => id);
  assert.deepEqual(appearances, [5, 6, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20]);
});

test('sniper: the bot reacts', () => {
  const w = fresh();
  w.p.pos = { x: w.m.size.w / 2, y: w.m.size.h / 2 };
  lockAim(w);
  const move = botMove(w);
  assert.ok(Math.abs(move.y) > Math.abs(move.x));
});

test('sniper: name is short', () => {
  const names = STRINGS['enemy.sniper'];
  assert.ok(names);
  assert.equal(names.length, 3);
  for (const name of names) assert.ok(name.length > 0 && [...name].length <= 16, name);
});

test('sniper: health table', () => {
  for (const id of [5, 20]) {
    const w = fresh(id);
    const published = design.hpTable.find((row) => row.id === id)?.rows.find((row) => row.kind === 'sniper');
    assert.ok(published, `missing Sniper Wala health table for mission ${id}`);

    const arrivals = Array.from({ length: 7 }, (_, minute) => {
      // The wave table's minute zero is the first arrival, not a placed enemy.
      w.tick = Math.max(1, Math.round((60 * minute) / DT));
      return spawn(w, 'sniper', w.p.pos, 0, false).hp;
    });
    assert.deepEqual(arrivals, published.hp, `mission ${id}`);
  }
});
