import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertBridgeGrace, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, worldWithoutWaves } from './mission-world.ts';
import assert from 'node:assert/strict';
import { spawn, updateEnemies } from '../../src/core/foes.ts';

const mission = missionById(6);

test('m6: record matches design', () => assertMissionRecord(mission));

test('m6: map is fair', () => assertMapFair(mission));

test('m6: goal', () => assertBridgeGrace(mission));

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
