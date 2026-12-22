import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { addBlast, fireWeapons, updateBlasts, updateSaathi, updateShots, vision } from '../../src/core/combat.ts';
import { DT, PLAYER, SAATHI_SLOTS } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { expectedLoadout, MISSIONS, missionById } from '../../src/core/data/missions.ts';
import { spawn, updateEnemies } from '../../src/core/foes.ts';
import { dist } from '../../src/core/geom.ts';
import { updateScript } from '../../src/core/goals.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { Saathi, World } from '../../src/core/types.ts';
import { isHidden } from '../../src/render/weather.ts';

function fresh(id: number, open = false) {
  const mission = missionById(id);
  return createWorld(open ? { ...mission, boxes: [], obstacles: [], placed: [], waves: [] } : mission, 7, expectedLoadout(id));
}

test('weather: night stops aiming past vision', () => {
  const w = fresh(5, true);
  const { x, y } = w.p.pos;
  const enemy = spawn(w, 'sipahi', { x: x + 300, y }, 0, false);
  fireWeapons(w);
  assert.equal(w.shots.length, 0);
  assert.equal(w.events.filter(({ type }) => type === 'fire').length, 0);

  enemy.pos.x = x + 200;
  w.p.cd.insas = 0;
  fireWeapons(w);
  assert.equal(w.shots.length, 1);
  assert.equal(w.events.filter(({ type }) => type === 'fire').length, 1);
});

test('weather: night limits saathi aim', () => {
  const w = fresh(5, true);
  const slot = SAATHI_SLOTS[0];
  const pos = { x: w.p.pos.x + slot.x, y: w.p.pos.y + slot.y };
  const saathi: Saathi = { kind: 'rifle', pos, cd: 0 };
  w.saathi = [saathi];
  const enemy = spawn(w, 'sipahi', { x: pos.x + 260, y: pos.y }, 0, false);
  updateSaathi(w);
  assert.equal(w.shots.length, 0);

  enemy.pos.x = pos.x + 200;
  saathi.cd = 0;
  updateSaathi(w);
  assert.equal(w.shots.length, 1);
});

test('weather: far enemy is hidden at night', () => {
  const w = fresh(5, true);
  const { x, y } = w.p.pos;
  const enemy = spawn(w, 'sipahi', { x: x + 280, y }, 0, false);
  assert.equal(isHidden(w, enemy), false);
  enemy.pos.x++;
  assert.equal(isHidden(w, enemy), true);
  assert.equal(isHidden(w, { ...enemy, kind: 'bunker' }), false);
  assert.equal(isHidden(w, { ...enemy, kind: 'boss' }), false);
  w.goal.flare = 1;
  assert.equal(isHidden(w, enemy), false);

  const storm = fresh(8, true);
  enemy.pos = { x: storm.p.pos.x + 331, y: storm.p.pos.y };
  assert.equal(isHidden(storm, enemy), true);
  const draw = readFileSync(new URL('../../src/render/draw.ts', import.meta.url), 'utf8');
  assert.match(draw, /\bisHidden\(/);
});

function scriptTick(w: World): void {
  w.events = [];
  w.tick++;
  updateScript(w, w.tick * DT);
}

test('weather: flare fires on time and ends', () => {
  const w = fresh(5);
  const flareTicks: number[] = [];
  let end = 0;
  while (w.tick < Math.round(65 / DT)) {
    const lit = w.goal.flare > 0;
    scriptTick(w);
    for (const event of w.events) if (event.type === 'flare') flareTicks.push(w.tick);
    if (lit && w.goal.flare <= 0) end = w.tick;
    if (w.tick === Math.round(31 / DT)) assert.equal(w.goal.flare, 0);
  }

  assert.equal(flareTicks.length, 2);
  assert.ok(Math.abs(flareTicks[0]! - Math.round(32 / DT)) <= 1);
  assert.ok(Math.abs(flareTicks[1]! - Math.round(64 / DT)) <= 1);
  assert.ok(Math.abs(end - Math.round(38 / DT)) <= 1);
});

test('weather: roshni lifts the night', () => {
  const night = fresh(5);
  const storm = fresh(18);
  assert.equal(vision(night), 250);
  night.p.reveal = 12;
  storm.p.reveal = 12;
  assert.equal(vision(night), 9999);
  assert.equal(vision(storm), 280);
});

const stormMissions = [8, 14, 18];

test('weather: blizzard slows the soldier', () => {
  for (const id of stormMissions) {
    const w = fresh(id, true);
    const blizzard = w.m.modifiers.blizzard;
    assert.ok(blizzard);
    const start = { ...w.p.pos };
    step(w, { mx: 1, my: 0, pick: -1 });
    assert.ok(Math.abs(dist(start, w.p.pos) - PLAYER.speed * blizzard.playerSpeed * DT) < 1e-8, `mission ${id}`);
  }
});

test('weather: blizzard slows the enemy', () => {
  for (const id of stormMissions) {
    const w = fresh(id, true);
    const blizzard = w.m.modifiers.blizzard;
    assert.ok(blizzard);
    const pos = { x: w.p.pos.x + 200, y: w.p.pos.y };
    const enemy = spawn(w, 'sipahi', pos, 0, false);
    step(w, { mx: 0, my: 0, pick: -1 });
    assert.ok(Math.abs(dist(pos, enemy.pos) - ENEMIES.sipahi.speed * blizzard.enemySpeed * DT) < 1e-8, `mission ${id}`);
  }
});

test('weather: storm vision takes the smaller limit', () => {
  assert.equal(vision(fresh(8)), 300);
  assert.equal(vision(fresh(14)), 360);
  const w = fresh(18);
  assert.equal(vision(w), 280);
  w.goal.flare = 1;
  assert.equal(vision(w), 280);

  const night = w.m.modifiers.night;
  assert.ok(night);
  w.m = { ...w.m, modifiers: { ...w.m.modifiers, night: { ...night, vision: 250 } } };
  w.goal.flare = 0;
  assert.equal(vision(w), 250);
  w.goal.flare = 1;
  assert.equal(vision(w), 280);
});

function firstVolley(w: World): void {
  const shelling = w.m.modifiers.shelling;
  assert.ok(shelling);
  const deadline = Math.round(shelling.every / DT) + 1;
  while (w.tick < deadline && w.blasts.length === 0) scriptTick(w);
  assert.ok(w.blasts.length > 0, `mission ${w.m.id}: missing volley`);
}

test('weather: shelling matches each mission table', () => {
  const shelled = MISSIONS.filter(({ modifiers }) => modifiers.shelling);
  assert.ok(shelled.length > 0);
  for (const { id, modifiers } of shelled) {
    const shelling = modifiers.shelling;
    assert.ok(shelling);
    const w = fresh(id);
    firstVolley(w);
    assert.equal(w.blasts.length, shelling.count, `mission ${id}`);
    for (const blast of w.blasts) {
      assert.equal(blast.side, 'them');
      assert.equal(blast.tag, 'shell');
      assert.equal(blast.r, shelling.radius);
      assert.equal(blast.damage, shelling.damage);
      assert.equal(blast.fuse, shelling.fuse);
    }
  }
});

test('weather: shells land near and hit once', () => {
  const w = fresh(7);
  firstVolley(w);
  assert.equal(w.blasts.length, 2);
  const { x, y } = w.p.pos;
  for (const { pos } of w.blasts) {
    assert.ok(Math.abs(pos.x - x) <= 200);
    assert.ok(Math.abs(pos.y - y) <= 200);
  }

  const shelling = w.m.modifiers.shelling;
  assert.ok(shelling);
  for (const [distance, hit] of [[0, true], [shelling.radius + 1, false]] as const) {
    w.blasts = [];
    w.events = [];
    const hp = w.p.hp;
    addBlast(w, 'them', { x: x + distance, y }, shelling.radius, shelling.damage, shelling.fuse, 'shell');
    for (let tick = 0; tick < Math.ceil(shelling.fuse / DT) + 3; tick++) updateBlasts(w);
    assert.equal(w.events.filter(({ type }) => type === 'boom').length, 1);
    assert.equal(w.events.filter(({ type }) => type === 'hurt').length, hit ? 1 : 0);
    assert.equal(w.p.hp, hp - (hit ? shelling.damage * w.m.scale.dmg : 0));
  }
});

test('weather: boulders roll on the clock', () => {
  for (const id of [9, 19]) {
    const w = fresh(id);
    const rockfall = w.m.modifiers.rockfall;
    assert.ok(rockfall);
    const tick = Math.round(rockfall.every / DT);
    while (w.tick < tick && w.shots.length === 0) scriptTick(w);
    assert.equal(w.tick * DT, rockfall.every, `mission ${id}`);
    assert.equal(w.shots.length, 1);
    const rock = w.shots[0]!;
    assert.equal(rock.side, 'rock');
    assert.equal(rock.pos.y, w.p.pos.y - 760);
    assert.ok(Math.abs(rock.pos.x - w.p.pos.x) <= 300);
    assert.ok(rock.pos.x >= 40 && rock.pos.x <= w.m.size.w - 40);
    assert.deepEqual(rock.vel, { x: 0, y: rockfall.speed });
  }
});

function rollBoulder(w: World, above: number): void {
  const rockfall = w.m.modifiers.rockfall;
  assert.ok(rockfall);
  w.shots.push({
    side: 'rock', pos: { x: w.p.pos.x, y: w.p.pos.y - above },
    vel: { x: 0, y: rockfall.speed }, damage: rockfall.damage, pierce: 0, life: 9, r: 24, hit: [],
  });
  for (let tick = 0; tick < 2 / DT; tick++) updateShots(w);
}

test('weather: a boulder hurts only once', () => {
  const w = fresh(9, true);
  const hp = w.p.hp;
  rollBoulder(w, 60);
  assert.equal(w.events.filter(({ type }) => type === 'hurt').length, 1);
  assert.equal(w.p.hp, hp - w.m.modifiers.rockfall!.damage * w.m.scale.dmg);
  assert.ok(w.shots[0]!.pos.y > w.p.pos.y);
});

test('weather: a boulder breaks on cover', () => {
  for (const [kind, stops] of [
    ['rock', true], ['post', true], ['truck', true], ['sandbag', false], ['wire', false],
  ] as const) {
    const w = fresh(9, true);
    w.m = { ...w.m, obstacles: [{ kind, pos: { x: w.p.pos.x, y: w.p.pos.y - 90 }, r: 30 }] };
    const hp = w.p.hp;
    rollBoulder(w, 180);
    assert.equal(w.shots.length, stops ? 0 : 1, kind);
    assert.equal(w.p.hp, hp - (stops ? 0 : w.m.modifiers.rockfall!.damage * w.m.scale.dmg), kind);
  }
});

test('weather: march walks down and turns close', () => {
  const w = fresh(6, true);
  const { x, y } = w.p.pos;
  const far = { x: x + 180, y: y + 240 };
  const near = { x: x + 100, y };
  const marching = spawn(w, 'sipahi', far, 0, false);
  const pursuing = spawn(w, 'sipahi', near, 0, false);
  const exit = spawn(w, 'sipahi', { x, y: w.m.size.h - 31 }, 0, false);

  updateEnemies(w);
  assert.equal(marching.pos.x, far.x);
  assert.ok(marching.pos.y > far.y);
  assert.equal(pursuing.pos.y, y);
  assert.ok(pursuing.pos.x < near.x);
  assert.equal(w.goal.leaks, 1);
  assert.ok(!w.enemies.includes(exit));
  assert.equal(w.stats.kills, 0);
});

test('weather: march enemies come from far end', () => {
  for (const id of [6, 16]) {
    const w = fresh(id);
    const seen = new Set<number>();
    const end = Math.round(20 / DT);
    while (w.tick < end && (w.status === 'playing' || w.status === 'choosing')) {
      step(w, { mx: 0, my: 0, pick: w.status === 'choosing' ? 0 : -1 });
      for (const enemy of w.enemies) {
        if (enemy.fixed || seen.has(enemy.id)) continue;
        assert.ok(Math.abs(enemy.pos.y - 20) <= 10, `mission ${id}: ${enemy.kind} at y=${enemy.pos.y}`);
        seen.add(enemy.id);
      }
    }
    assert.equal(w.tick, end);
    assert.ok(seen.size > 0, `mission ${id}: no enemies arrived`);
  }
});
