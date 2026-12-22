import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DT } from '../../src/core/data/arsenal.ts';
import { step } from '../../src/core/sim.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { assertClearWeather, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, still, worldWithoutWaves } from './mission-world.ts';

const mission = missionById(2);

test('m2: record matches design', () => assertMissionRecord(mission));

test('m2: map is fair', () => assertMapFair(mission));

test('m2: goal', () => {
  const w = worldWithoutWaves(mission);
  const goal = w.m.objective;
  assert.equal(goal.kind, 'deliver');
  const stop = goal.stops[0]!;
  const half = Math.round(goal.holdSeconds / (2 * DT));

  w.p.pos = { ...stop };
  for (let tick = 0; tick < half; tick++) step(w, still);
  assert.equal(w.goal.step, 0);
  assert.ok(Math.abs(w.goal.hold - goal.holdSeconds / 2) < 1e-8);

  const held = w.goal.hold;
  w.p.pos = { ...mission.start };
  for (let tick = 0; tick < half; tick++) step(w, still);
  assert.equal(w.goal.hold, held);
  assert.equal(w.goal.step, 0);

  w.p.pos = { ...stop };
  for (let tick = 0; tick < half; tick++) step(w, still);
  // The floating-point hold accumulator can reach its boundary one tick late.
  if (w.goal.step === 0) step(w, still);
  assert.equal(w.goal.step, 1);
  assert.equal(w.goal.hold, 0);
});

test('m2: weather', () => assertClearWeather(mission));

test('m2: first arrivals', () => assertFirstArrivals(mission));

test('m2: crates and radio', () => assertMissionSchedule(mission, [['hawai', 90]], [1, 75]));

test('m2: strings', () => assertMissionStrings(mission.id));
