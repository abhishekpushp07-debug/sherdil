import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertSurvivalClock, worldWithoutWaves } from './mission-world.ts';
import assert from 'node:assert/strict';
import { vision } from '../../src/core/combat.ts';
import { DT, PLAYER } from '../../src/core/data/arsenal.ts';
import { step } from '../../src/core/sim.ts';

const mission = missionById(8);

test('m8: record matches design', () => assertMissionRecord(mission));

test('m8: map is fair', () => assertMapFair(mission));

test('m8: goal', () => assertSurvivalClock(mission, 300));

test('m8: weather', () => {
  const w = worldWithoutWaves({ ...mission, obstacles: [] });
  assert.deepEqual(w.m.modifiers.blizzard, { playerSpeed: 0.75, enemySpeed: 0.7, vision: 300 });
  assert.equal(vision(w), 300);
  const { x, y } = w.p.pos;
  for (let tick = 0; tick < 1 / DT; tick++) step(w, { mx: 1, my: 0, pick: -1 });
  assert.ok(Math.abs(w.p.pos.x - x - PLAYER.speed * 0.75) < 1e-8);
  assert.equal(w.p.pos.y, y);
});

test('m8: first arrivals', () => assertFirstArrivals(mission));

test('m8: crates and radio', () => assertMissionSchedule(mission, [['gussa', 120], ['tiranga', 220]], [1, 150]));

test('m8: strings', () => assertMissionStrings(mission.id));
