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
import { createWorld } from '../../src/core/sim.ts';
import type { EnemyDef, Vec, World } from '../../src/core/types.ts';

const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
  enemies: EnemyDef[];
  hpTable: { id: number; rows: { kind: string; hp: number[] }[] }[];
};

test('top: numbers match design', () => {
  const published = design.enemies.find((enemy) => enemy.kind === 'top');
  assert.ok(published);
  const { hp, speed, radius, touch, xp, attack } = ENEMIES.top;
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

test('top: health on arrival', () => {
  const w = fresh(10);
  const base = ENEMIES.top.hp;
  for (const [tick, hp] of [
    [0, Math.round(base * w.m.scale.hp)],
    [1, base],
    [Math.round(120 / DT), Math.round(base * (1 + w.m.scale.growth * 2))],
  ] as const) {
    w.tick = tick;
    const e = spawn(w, 'top', w.p.pos, 0, false);
    assert.equal(e.hp, hp, `health at tick ${tick}`);
    assert.equal(e.maxHp, hp, `maximum health at tick ${tick}`);
  }
});

function fireGun(w: World): void {
  const gun = spawn(w, 'top', { x: w.p.pos.x + 300, y: w.p.pos.y }, 0, false);
  gun.cd = 0;
  updateEnemies(w);
}

test('top: brain one', () => {
  const w = fresh();
  fireGun(w);
  assert.deepEqual(w.blasts, [{
    side: 'them', pos: w.p.pos, r: 70, damage: 20, fuse: 1.5, total: 1.5, tag: 'shell',
  }]);
});

test('top: brain two', () => {
  for (const [distance, damage] of [[70, 20], [71, 0]] as const) {
    const w = fresh();
    fireGun(w);
    const hp = w.p.hp;
    const ticks = Math.round(1.5 / DT);
    for (let i = 0; i < ticks - 1; i++) updateBlasts(w);
    assert.equal(w.p.hp, hp);
    w.p.pos.x += distance;
    updateBlasts(w);
    assert.equal(w.blasts.length, 0);
    assert.equal(w.events.filter(({ type }) => type === 'boom').length, 1);
    assert.equal(w.stats.hurtBy.shell, damage * w.m.scale.dmg);
    assert.equal(w.p.hp, hp - damage * w.m.scale.dmg);
  }
});

test('top: brain three', () => {
  for (const tick of [0, 1]) {
    const w = fresh();
    w.tick = tick;
    const pos = { x: w.p.pos.x + 200, y: w.p.pos.y };
    const gun = spawn(w, 'top', pos, 0, false);
    for (let i = 0; i < 1 / DT; i++) updateEnemies(w);

    assert.equal(gun.pos.y, pos.y);
    const expected = tick === 0 ? pos.x : pos.x + ENEMIES.top.speed;
    assert.ok(Math.abs(gun.pos.x - expected) < 1e-8);
  }
});

test('top: falls and is counted', () => {
  for (const mission of [1, 6]) {
    const w = fresh(mission);
    const pos = { x: w.p.pos.x + 60, y: w.p.pos.y };
    const enemy = spawn(w, 'top', pos, 0, false);
    const damage = enemy.hp;
    hurtEnemy(w, enemy, damage);
    hurtEnemy(w, enemy, damage);

    assert.equal(enemy.hp, 0);
    assert.equal(w.stats.kills, 1);
    assert.equal(w.stats.byKind.top, 1);
    assert.deepEqual(w.pickups, mission === 1 ? [{ kind: 'josh', pos, value: 6 }] : []);
    assert.equal(w.p.xp, mission === 6 ? 6 : 0);
    assert.equal(w.stats.joshCollected, mission === 6 ? 6 : 0);
  }
});

function assertInMap(w: World, { x, y }: Vec): void {
  assert.ok(x >= 0 && x <= w.m.size.w && y >= 0 && y <= w.m.size.h, `outside map at (${x}, ${y})`);
}

test('top: obstacles', () => {
  const w = fresh();
  w.tick = 1;
  const { x, y } = w.p.pos;
  const start = { x: x - 680, y };
  const rock = { kind: 'rock', pos: { x: x - 610, y }, r: 30 } as const;
  w.m = { ...w.m, obstacles: [rock] };
  const walker = spawn(w, 'top', start, 0, false);

  const clearance = rock.r + ENEMIES.top.radius;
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
  const slowed = spawn(wired, 'top', start, 0, false);
  for (let i = 0; i < 1 / DT; i++) {
    updateEnemies(wired);
    assertInMap(wired, slowed.pos);
  }
  assert.ok(Math.abs(dist(start, slowed.pos) - ENEMIES.top.speed / 2) < 1e-8);
});

test('top: crowd', () => {
  const w = fresh();
  w.tick = 1;
  const { x, y } = w.p.pos;
  const crowd = Array.from({ length: 20 }, (_, i) => {
    const angle = i * 2 * Math.PI / 20;
    return spawn(w, 'top', { x: x + 500 + 6 * Math.cos(angle), y: y + 6 * Math.sin(angle) }, 0, false);
  });

  for (let i = 0; i < 2 / DT; i++) {
    updateEnemies(w);
    for (const e of crowd) assertInMap(w, e.pos);
  }
  assert.equal(w.enemies.length, crowd.length);
  for (const [i, e] of crowd.entries()) {
    for (const other of crowd.slice(i + 1)) {
      assert.ok(dist(e.pos, other.pos) >= ENEMIES.top.radius, `overlap between ${e.id} and ${other.id}`);
    }
  }
});

test('top: appears in the right missions', () => {
  const appearances = MISSIONS
    .filter((mission) => mission.waves.some(({ kind }) => kind === 'top') || mission.placed.some(({ kind }) => kind === 'top'))
    .map(({ id }) => id);
  assert.deepEqual(appearances, [7, 10, 11, 13, 17, 18, 20]);
});

test('top: the bot reacts', () => {
  const w = fresh();
  w.p.pos = { x: w.m.size.w / 2, y: w.m.size.h / 2 };
  fireGun(w);
  w.p.pos.x += 35;
  assert.ok(botMove(w).x > 0);
});

test('top: name is short', () => {
  const names = STRINGS['enemy.top'];
  assert.ok(names);
  assert.equal(names.length, 3);
  for (const name of names) assert.ok(name.length > 0 && [...name].length <= 16, name);
});

test('top: health table', () => {
  for (const id of [7, 20]) {
    const w = fresh(id);
    const published = design.hpTable.find((row) => row.id === id)?.rows.find((row) => row.kind === 'top');
    assert.ok(published, `missing Top Wala health table for mission ${id}`);

    const arrivals = Array.from({ length: 7 }, (_, minute) => {
      // The wave table's minute zero is the first arrival, not a placed enemy.
      w.tick = Math.max(1, Math.round((60 * minute) / DT));
      return spawn(w, 'top', w.p.pos, 0, false).hp;
    });
    assert.deepEqual(arrivals, published.hp, `mission ${id}`);
  }
});
