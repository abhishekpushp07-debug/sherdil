import assert from 'node:assert/strict';
import { test } from 'node:test';
import { step } from '../../src/core/sim.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { assertClearWeather, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, still, worldWithoutWaves } from './mission-world.ts';

const mission = missionById(3);

test('m3: record matches design', () => assertMissionRecord(mission));

test('m3: map is fair', () => assertMapFair(mission));

test('m3: goal', () => {
  const w = worldWithoutWaves(mission);
  const targets = w.enemies.filter(({ target }) => target);
  assert.ok(targets.length > 1);
  const final = targets.at(-1)!;
  for (const enemy of targets.slice(0, -1)) enemy.hp = 0;
  step(w, still);
  assert.equal(w.status, 'playing');
  final.hp = 0;
  step(w, still);
  assert.equal(w.status, 'won');
});

test('m3: weather', () => assertClearWeather(mission));

test('m3: first arrivals', () => assertFirstArrivals(mission));

test('m3: crates and radio', () => assertMissionSchedule(mission, [['gussa', 120]], [1, 100]));

test('m3: strings', () => assertMissionStrings(mission.id));
