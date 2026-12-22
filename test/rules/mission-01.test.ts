import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DT } from '../../src/core/data/arsenal.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { step } from '../../src/core/sim.ts';
import { assertClearWeather, assertFirstArrivals, assertMissionSchedule, assertMapFair, assertMissionRecord, assertMissionStrings, still, worldWithoutWaves } from './mission-world.ts';

const mission = missionById(1);

test('m1: record matches design', () => assertMissionRecord(mission));

test('m1: map is fair', () => assertMapFair(mission));

test('m1: goal', () => {
  const w = worldWithoutWaves(mission);
  const lastTick = Math.round(180 / DT);
  for (let i = 1; i < lastTick; i++) step(w, still);
  assert.equal(w.tick, lastTick - 1);
  assert.equal(w.status, 'playing');
  step(w, still);
  assert.equal(w.tick, lastTick);
  assert.equal(w.status, 'won');
  assert.ok(w.events.some(event => event.type === 'end' && event.won));
});

test('m1: weather', () => assertClearWeather(mission));

test('m1: first arrivals', () => assertFirstArrivals(mission));

test('m1: crates and radio', () => assertMissionSchedule(mission, [['gussa', 110]], [1, 90]));

test('m1: strings', () => assertMissionStrings(mission.id));
