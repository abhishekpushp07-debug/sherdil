import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DT, PLAYER } from '../../src/core/data/arsenal.ts';
import { step } from '../../src/core/sim.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { assertClearWeather, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, still, worldWithoutWaves } from './mission-world.ts';

const mission = missionById(4);

test('m4: record matches design', () => assertMissionRecord(mission));

test('m4: map is fair', () => assertMapFair(mission));

test('m4: goal', () => {
  const w = worldWithoutWaves(mission);
  const goal = w.m.objective;
  assert.equal(goal.kind, 'rescue');
  w.p.pos = { ...goal.casualties[0]! };
  const ticks = Math.round(goal.liftSeconds / DT);
  for (let tick = 1; tick < ticks; tick++) step(w, still);
  assert.equal(w.p.carrying, 0);
  step(w, still);
  if (!w.p.carrying) step(w, still);
  assert.equal(w.p.carrying, 1);
  assert.equal(w.goal.step, 1);

  const x = w.p.pos.x;
  step(w, { mx: 1, my: 0, pick: -1 });
  assert.ok(Math.abs(w.p.pos.x - x - PLAYER.speed * 0.6 * DT) < 1e-8);
});

test('m4: weather', () => assertClearWeather(mission));

test('m4: first arrivals', () => assertFirstArrivals(mission));

test('m4: crates and radio', () => assertMissionSchedule(mission, [['gussa', 60], ['tiranga', 150]], [1, 120]));

test('m4: strings', () => assertMissionStrings(mission.id));
