import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, still, worldWithoutWaves } from './mission-world.ts';
import assert from 'node:assert/strict';
import { DT } from '../../src/core/data/arsenal.ts';
import { step } from '../../src/core/sim.ts';
import { spawn, updateEnemies } from '../../src/core/foes.ts';

const mission = missionById(6);

test('m6: record matches design', () => assertMissionRecord(mission));

test('m6: map is fair', () => assertMapFair(mission));

test('m6: goal', () => {
  const w = worldWithoutWaves(mission);
  const goal = w.m.objective;
  assert.equal(goal.kind, 'hold');
  for (let tick = 0; tick < 120 && w.p.pos.y >= goal.zone.y; tick++) {
    step(w, { mx: 0, my: -1, pick: -1 });
  }
  assert.ok(w.p.pos.y < goal.zone.y);
  assert.equal(w.status, 'playing');
  const grace = Math.round(goal.graceSeconds / DT);
  for (let tick = 1; tick < grace; tick++) step(w, still);
  assert.equal(w.status, 'playing');
  for (let tick = 0; tick < 2 && w.status === 'playing'; tick++) step(w, still);
  assert.equal(w.status, 'lost');
  assert.ok(w.goal.outside > goal.graceSeconds);
  assert.equal(w.goal.leaks, 0);
});

test('m6: weather', () => {
  const w = worldWithoutWaves(mission);
  assert.equal(w.m.modifiers.march, true);
  const pos = { x: w.p.pos.x + 180, y: w.p.pos.y + 240 };
  const enemy = spawn(w, 'sipahi', pos, 0, false);
  updateEnemies(w);
  assert.equal(enemy.pos.x, pos.x);
  assert.ok(enemy.pos.y > pos.y);
});

test('m6: first arrivals', () => assertFirstArrivals(mission));

test('m6: crates and radio', () => assertMissionSchedule(mission, [['gussa', 100], ['hawai', 170]], [1, 105]));

test('m6: strings', () => assertMissionStrings(mission.id));
