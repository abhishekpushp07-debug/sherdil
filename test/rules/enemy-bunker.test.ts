import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { botMove } from '../../src/core/bot.ts';
import { hurtEnemy } from '../../src/core/combat.ts';
import { DT, PLAYER } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { expectedLoadout, MISSIONS, missionById } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { spawn, updateEnemies } from '../../src/core/foes.ts';
import { dist } from '../../src/core/geom.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { EnemyDef, MissionDef, Vec, World } from '../../src/core/types.ts';

const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
  enemies: EnemyDef[];
  missions: MissionDef[];
};

test('bunker: numbers match design', () => {
  const published = design.enemies.find((enemy) => enemy.kind === 'bunker');
  assert.ok(published);
  const { hp, speed, radius, touch, xp, attack } = ENEMIES.bunker;
  assert.deepEqual({ hp, speed, radius, touch, xp, attack }, {
    hp: published.hp,
    speed: published.speed,
    radius: published.radius,
    touch: published.touch,
    xp: published.xp,
    attack: published.attack,
  });
});

test('bunker: health on arrival', () => {
  for (const id of [10, 20]) {
    const mission = missionById(id);
    const w = createWorld(mission, 7, expectedLoadout(id));
    const bunkers = w.enemies.filter(({ kind }) => kind === 'bunker');
    assert.ok(bunkers.length > 0);
    assert.equal(bunkers.length, mission.placed.filter(({ kind }) => kind === 'bunker').length);
    const hp = Math.round(ENEMIES.bunker.hp * mission.scale.hp);
    for (const bunker of bunkers) {
      assert.equal(bunker.hp, hp, `mission ${id}`);
      assert.equal(bunker.maxHp, hp, `mission ${id} maximum health`);
    }
  }
});

function fresh() {
  const mission = missionById(1);
  return createWorld({ ...mission, boxes: [], obstacles: [], placed: [], waves: [] }, 7, expectedLoadout(1));
}

test('bunker: brain one', () => {
  for (const [angle, range, expected] of [
    [0, 300, 4],
    [Math.PI, 300, 0],
    [0, 430, 4],
    [0, 431, 0],
    [0.86, 300, 4],
    [0.88, 300, 0],
  ] as const) {
    const w = fresh();
    const pos = { ...w.p.pos };
    w.p.pos = { x: pos.x + Math.cos(angle) * range, y: pos.y + Math.sin(angle) * range };
    const bunker = spawn(w, 'bunker', pos, 0, false);
    bunker.cd = 0;
    updateEnemies(w);

    assert.equal(w.shots.length, expected, `angle ${angle}, range ${range}`);
    assert.ok(w.shots.every(({ side }) => side === 'them'));
  }
});

test('bunker: brain two', () => {
  const w = fresh();
  const pos = { ...w.p.pos };
  const bunker = spawn(w, 'bunker', pos, 0, false);
  for (const [angle, expected] of [[0, 10], [Math.PI, 100], [Math.PI / 2, 100]] as const) {
    w.p.pos = { x: pos.x + 200 * Math.cos(angle), y: pos.y + 200 * Math.sin(angle) };
    const before = bunker.hp;
    hurtEnemy(w, bunker, 100);
    assert.equal(before - bunker.hp, expected, `incoming damage at angle ${angle}`);
  }
});

test('bunker: brain three', () => {
  const w = fresh();
  const start = { ...w.p.pos };
  const pos = { x: start.x + 90, y: start.y };
  const bunker = spawn(w, 'bunker', pos, 0, false);
  w.p.weapons.insas = 0;
  const clearance = ENEMIES.bunker.radius + PLAYER.r;
  for (let i = 0; i < 10 / DT; i++) {
    step(w, { mx: 1, my: 0, pick: -1 });
    assert.ok(dist(w.p.pos, bunker.pos) >= clearance - 1e-8);
  }
  assert.equal(w.tick, 10 / DT);
  assert.deepEqual(bunker.pos, pos);
  assert.ok(w.p.pos.x > start.x);
  assert.ok(Math.abs(w.p.pos.x - (pos.x - clearance)) < 1e-8);
});

test('bunker: falls and is counted', () => {
  const w = fresh();
  const pos = { x: w.p.pos.x + 60, y: w.p.pos.y };
  const bunker = spawn(w, 'bunker', pos, 0, false);
  const damage = bunker.hp;
  hurtEnemy(w, bunker, damage);
  hurtEnemy(w, bunker, damage);

  assert.equal(bunker.hp, 0);
  assert.equal(w.stats.kills, 1);
  assert.equal(w.stats.byKind.bunker, 1);
  assert.deepEqual(w.pickups, [{ kind: 'josh', pos, value: 20 }]);
  assert.deepEqual(w.events, [{ type: 'kill', kind: 'bunker', pos }]);
});

function assertInMap(w: World, { x, y }: Vec): void {
  assert.ok(x >= 0 && x <= w.m.size.w && y >= 0 && y <= w.m.size.h, `outside map at (${x}, ${y})`);
}

test('bunker: obstacles', () => {
  const w = fresh();
  const pos = { x: w.p.pos.x + 90, y: w.p.pos.y };
  w.m = { ...w.m, obstacles: [
    { kind: 'rock', pos: { x: pos.x + 45, y: pos.y }, r: 30 },
    { kind: 'wire', pos: { x: pos.x, y: pos.y + 18 }, r: 30 },
  ] };
  const bunker = spawn(w, 'bunker', pos, 0, false);
  for (let i = 0; i < 2 / DT; i++) {
    updateEnemies(w);
    assert.deepEqual(bunker.pos, pos);
    assertInMap(w, bunker.pos);
  }
});

test('bunker: crowd', () => {
  const w = fresh();
  const pos = { x: w.p.pos.x + 300, y: w.p.pos.y };
  const bunker = spawn(w, 'bunker', pos, 0, false);
  const crowd = Array.from({ length: 20 }, (_, i) => {
    const angle = i * 2 * Math.PI / 20;
    return spawn(w, 'sipahi', { x: pos.x + 6 * Math.cos(angle), y: pos.y + 6 * Math.sin(angle) }, 0, false);
  });

  for (let i = 0; i < 2 / DT; i++) {
    updateEnemies(w);
    assert.deepEqual(bunker.pos, pos);
    for (const enemy of crowd) assertInMap(w, enemy.pos);
  }
  assert.equal(w.enemies.length, crowd.length + 1);
});

test('bunker: appears in the right missions', () => {
  const appearances = MISSIONS
    .filter((mission) => mission.waves.some(({ kind }) => kind === 'bunker') || mission.placed.some(({ kind }) => kind === 'bunker'))
    .map(({ id }) => id);
  assert.deepEqual(appearances, [3, 9, 10, 13, 17, 19, 20]);
});

test('bunker: the bot reacts', () => {
  const w = fresh();
  w.p.pos = { x: w.m.size.w / 2, y: w.m.size.h / 2 };
  spawn(w, 'bunker', { x: w.p.pos.x + 200, y: w.p.pos.y }, Math.PI, false);
  const move = botMove(w);
  assert.ok(Math.abs(move.y) > Math.abs(move.x));
});

test('bunker: name is short', () => {
  const names = STRINGS['enemy.bunker'];
  assert.ok(names);
  assert.equal(names.length, 3);
  for (const name of names) assert.ok(name.length > 0 && [...name].length <= 16, name);
});

test('bunker: health table', () => {
  const publishedBunker = design.enemies.find(({ kind }) => kind === 'bunker');
  assert.ok(publishedBunker);
  for (const id of [3, 20]) {
    const publishedMission = design.missions.find((mission) => mission.id === id);
    assert.ok(publishedMission, `missing published mission ${id}`);
    const hp = Math.round(publishedBunker.hp * publishedMission.scale.hp);
    const mission = missionById(id);
    // Isolate actual placements from waves and other fights while the clock runs.
    const placed = mission.placed.filter(({ kind }) => kind === 'bunker');
    const w = createWorld({
      ...mission, placed, waves: [], objective: { kind: 'survive', seconds: 7 * 60 },
    }, 7, expectedLoadout(id));
    w.p.weapons.insas = 0;
    assert.ok(placed.length > 0);

    for (let minute = 0; minute <= 6; minute++) {
      const tick = Math.round((60 * minute) / DT);
      while (w.tick < tick && w.status === 'playing') step(w, { mx: 0, my: 0, pick: -1 });
      assert.equal(w.tick, tick, `mission ${id} clock at minute ${minute}`);
      assert.equal(w.enemies.length, placed.length);
      for (const bunker of w.enemies) {
        assert.equal(bunker.hp, hp, `mission ${id} health at minute ${minute}`);
        assert.equal(bunker.maxHp, hp, `mission ${id} maximum health at minute ${minute}`);
      }
    }
  }
});
