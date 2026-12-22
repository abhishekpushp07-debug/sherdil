import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { botMove } from '../../src/core/bot.ts';
import { hurtEnemy } from '../../src/core/combat.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { expectedLoadout, MISSIONS, missionById } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { bossShielded, spawn, updateEnemies } from '../../src/core/foes.ts';
import { dist } from '../../src/core/geom.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { EnemyDef, MissionDef, Vec, World } from '../../src/core/types.ts';

const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
  enemies: EnemyDef[];
  missions: MissionDef[];
};

test('boss: numbers match design', () => {
  const published = design.enemies.find((enemy) => enemy.kind === 'boss');
  assert.ok(published);
  const { hp, speed, radius, touch, xp, attack } = ENEMIES.boss;
  assert.deepEqual({ hp, speed, radius, touch, xp, attack }, {
    hp: published.hp,
    speed: published.speed,
    radius: published.radius,
    touch: published.touch,
    xp: published.xp,
    attack: published.attack,
  });
});

test('boss: health on arrival', () => {
  for (const id of [10, 20]) {
    const mission = missionById(id);
    const w = createWorld(mission, 7, expectedLoadout(id));
    const boss = w.enemies.find(({ kind }) => kind === 'boss');
    assert.ok(boss?.fixed);
    const hp = Math.round(ENEMIES.boss.hp * mission.scale.hp);
    assert.equal(boss.hp, hp, `mission ${id}`);
    assert.equal(boss.maxHp, hp, `mission ${id} maximum health`);
  }
});

function fresh(id = 1) {
  const mission = missionById(id);
  return createWorld({ ...mission, boxes: [], obstacles: [], placed: [], waves: [] }, 7, expectedLoadout(id));
}

test('boss: brain one', () => {
  const w = fresh();
  const { x, y } = w.p.pos;
  const boss = spawn(w, 'boss', { x: x + 300, y }, 0, false);
  const left = spawn(w, 'bunker', { x: x + 100, y: y + 100 }, 0, false);
  const right = spawn(w, 'bunker', { x: x + 300, y: y + 100 }, 0, false);
  const start = boss.hp;

  assert.ok(bossShielded(w));
  hurtEnemy(w, boss, 500);
  assert.equal(boss.hp, start);
  left.hp = 0;
  hurtEnemy(w, boss, 500);
  assert.equal(boss.hp, start);
  right.hp = 0;
  assert.equal(bossShielded(w), false);
  hurtEnemy(w, boss, 500);
  assert.equal(boss.hp, start - 500);
});

test('boss: brain two', () => {
  for (const [ratio, offset, bullets, shells, speedFactor] of [
    [0.66, 1, 3, 0, 1],
    [0.66, 0, 4, 3, 1],
    [0.33, 1, 4, 3, 1],
    [0.33, 0, 5, 3, 1.6],
  ] as const) {
    const w = fresh();
    const pos = { x: w.p.pos.x + 300, y: w.p.pos.y };
    const boss = spawn(w, 'boss', pos, 0, false);
    boss.hp = boss.maxHp * ratio + offset;
    boss.cd = 0;
    boss.shellCd = 0;
    updateEnemies(w);

    assert.equal(w.shots.length, bullets, `bullet fan at ${boss.hp} HP`);
    assert.ok(w.shots.every(({ side }) => side === 'them'));
    assert.equal(w.blasts.length, shells, `shells at ${boss.hp} HP`);
    assert.ok(w.blasts.every(({ tag, side }) => tag === 'shell' && side === 'them'));
    assert.ok(Math.abs(dist(pos, boss.pos) - ENEMIES.boss.speed * speedFactor * DT) < 1e-8);
  }
});

test('boss: brain three', () => {
  const w = fresh(10);
  const pos = { x: w.p.pos.x, y: w.p.pos.y - 1500 };
  const boss = spawn(w, 'boss', pos, 0, false);
  spawn(w, 'bunker', { x: pos.x + 300, y: pos.y }, 0, false);
  const arrivalTicks: number[] = [];
  let seen = w.enemies.length;
  for (let tick = 1; tick <= Math.round(13 / DT); tick++) {
    w.tick = tick;
    updateEnemies(w);
    if (w.enemies.length === seen) continue;
    arrivalTicks.push(tick);
    const newEnemies = w.enemies.slice(seen);
    assert.deepEqual(newEnemies.map(({ kind }) => kind), ['sipahi', 'tez', 'sipahi', 'tez']);
    for (const enemy of newEnemies) assert.ok(dist(enemy.pos, boss.pos) < 130);
    seen = w.enemies.length;
  }

  assert.ok(bossShielded(w));
  assert.equal(w.enemies.length, 10);
  assert.equal(arrivalTicks.length, 2);
  const [first, second] = arrivalTicks as [number, number];
  // Floating-point countdowns can expire one tick beyond a whole-second boundary.
  assert.ok(first >= 4 / DT && first <= 4 / DT + 1);
  assert.ok(second - first >= 6 / DT && second - first <= 6 / DT + 1);
});

test('boss: falls and is counted', () => {
  const w = fresh();
  const pos = { x: w.p.pos.x + 300, y: w.p.pos.y };
  const boss = spawn(w, 'boss', pos, 0, false);
  const damage = boss.hp;
  hurtEnemy(w, boss, damage);
  hurtEnemy(w, boss, damage);

  assert.equal(boss.hp, 0);
  assert.equal(w.stats.kills, 1);
  assert.equal(w.stats.byKind.boss, 1);
  assert.deepEqual(w.pickups, []);
  assert.deepEqual(w.events, [{ type: 'kill', kind: 'boss', pos }]);
});

function assertInMap(w: World, { x, y }: Vec): void {
  assert.ok(x >= 0 && x <= w.m.size.w && y >= 0 && y <= w.m.size.h, `outside map at (${x}, ${y})`);
}

test('boss: obstacles', () => {
  const w = fresh();
  const { x, y } = w.p.pos;
  const start = { x: x - 200, y };
  const rock = { kind: 'rock', pos: { x: x - 100, y }, r: 30 } as const;
  w.m = { ...w.m, obstacles: [rock] };
  const boss = spawn(w, 'boss', start, 0, false);
  const bunker = spawn(w, 'bunker', { x: start.x, y: y + 100 }, 0, false);

  for (let i = 0; i < 1 / DT; i++) {
    updateEnemies(w);
    assertInMap(w, boss.pos);
    assert.deepEqual(boss.pos, start);
  }

  bunker.hp = 0;
  const clearance = rock.r + ENEMIES.boss.radius;
  for (let i = 0; i < 2 / DT; i++) {
    updateEnemies(w);
    assertInMap(w, boss.pos);
    assert.ok(dist(rock.pos, boss.pos) >= clearance - 1e-8);
  }
  assert.ok(Math.abs(boss.pos.x - (rock.pos.x - clearance)) < 1e-8);
  assert.equal(boss.pos.y, y);

  const wired = fresh();
  wired.m = { ...wired.m, obstacles: [{ kind: 'wire', pos: start, r: 100 }] };
  const slowed = spawn(wired, 'boss', start, 0, false);
  for (let i = 0; i < 1 / DT; i++) {
    updateEnemies(wired);
    assertInMap(wired, slowed.pos);
  }
  assert.ok(Math.abs(dist(start, slowed.pos) - ENEMIES.boss.speed / 2) < 1e-8);
});

test('boss: crowd', () => {
  for (const count of [1, 20]) {
    const w = fresh();
    const pos = { x: w.p.pos.x + 300, y: w.p.pos.y };
    const boss = spawn(w, 'boss', pos, 0, false);
    spawn(w, 'bunker', { x: pos.x + 130, y: pos.y }, 0, false);
    const crowd = Array.from({ length: count }, (_, i) => {
      const angle = i * 2 * Math.PI / count;
      const radius = count === 1 ? 20 : 6;
      return spawn(w, 'sipahi', { x: pos.x + radius * Math.cos(angle), y: pos.y + radius * Math.sin(angle) }, 0, false);
    });

    updateEnemies(w);
    assert.ok(bossShielded(w));
    assert.deepEqual(boss.pos, pos);
    for (let i = 1; i < 2 / DT; i++) {
      updateEnemies(w);
      assert.deepEqual(boss.pos, pos);
      assertInMap(w, boss.pos);
      for (const enemy of crowd) assertInMap(w, enemy.pos);
    }
    assert.equal(w.enemies.length, count + 2);
  }
});

test('boss: appears in the right missions', () => {
  const appearances = MISSIONS
    .filter((mission) => mission.waves.some(({ kind }) => kind === 'boss') || mission.placed.some(({ kind }) => kind === 'boss'))
    .map(({ id }) => id);
  assert.deepEqual(appearances, [10, 20]);
});

test('boss: the bot reacts', () => {
  const w = fresh();
  spawn(w, 'boss', { x: w.p.pos.x + 150, y: w.p.pos.y }, 0, false);
  assert.ok(botMove(w).x < 0);
});

test('boss: name is short', () => {
  const names = STRINGS['enemy.boss'];
  assert.ok(names);
  assert.equal(names.length, 3);
  for (const name of names) assert.ok(name.length > 0 && [...name].length <= 16, name);
});

test('boss: health table', () => {
  const publishedBoss = design.enemies.find(({ kind }) => kind === 'boss');
  assert.ok(publishedBoss);
  for (const id of [10, 20]) {
    const publishedMission = design.missions.find((mission) => mission.id === id);
    assert.ok(publishedMission, `missing published mission ${id}`);
    const hp = Math.round(publishedBoss.hp * publishedMission.scale.hp);
    const mission = missionById(id);
    const placed = mission.placed.filter(({ kind }) => kind === 'boss' || kind === 'bunker');
    // Keep campaign placements shielded and isolate them from wave arrivals and reinforcements.
    const w = createWorld({ ...mission, placed, waves: [], maxAlive: placed.length }, 7, expectedLoadout(id));
    w.p.weapons.insas = 0;
    const boss = w.enemies.find(({ kind }) => kind === 'boss');
    assert.ok(boss?.fixed);
    assert.ok(bossShielded(w));

    for (let minute = 0; minute <= 6; minute++) {
      const tick = Math.round((60 * minute) / DT);
      while (w.tick < tick && w.status === 'playing') step(w, { mx: 0, my: 0, pick: -1 });
      assert.equal(w.tick, tick, `mission ${id} clock at minute ${minute}`);
      assert.equal(boss.hp, hp, `mission ${id} health at minute ${minute}`);
      assert.equal(boss.maxHp, hp, `mission ${id} maximum health at minute ${minute}`);
    }
  }
});
