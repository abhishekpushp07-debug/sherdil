import assert from 'node:assert/strict';
import { test } from 'node:test';

import { vision } from '../../src/core/combat.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertSurvivalClock, worldWithoutWaves } from './mission-world.ts';

const mission = missionById(5);

test('m5: record matches design', () => assertMissionRecord(mission));

test('m5: map is fair', () => assertMapFair(mission));

test('m5: goal', () => assertSurvivalClock(mission, 240));

test('m5: weather', () => {
  const w = worldWithoutWaves(mission);
  assert.deepEqual(w.m.modifiers, {
    night: { vision: 250, flareEvery: 32, flareFor: 6 },
    blizzard: null, shelling: null, rockfall: null, march: false,
  });
  assert.equal(vision(w), 250);
  w.goal.flare = 1;
  assert.equal(vision(w), 9999);
});

test('m5: first arrivals', () => assertFirstArrivals(mission));

test('m5: crates and radio', () => assertMissionSchedule(mission, [['roshni', 70], ['roshni', 170]], [1, 120]));

test('m5: strings', () => assertMissionStrings(mission.id));
