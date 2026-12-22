import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertNightVision, assertShelling, assertSurvivalClock } from './mission-world.ts';

const mission = missionById(15);

test('m15: record matches design', () => assertMissionRecord(mission));

test('m15: map is fair', () => assertMapFair(mission));

test('m15: goal', () => assertSurvivalClock(mission, 270));

test('m15: weather', () => {
  assertNightVision(mission, { vision: 260, flareEvery: 30, flareFor: 6 });
  assertShelling(mission, { every: 4.5, count: 2, radius: 76, damage: 24, fuse: 1.6 });
});

test('m15: first arrivals', () => assertFirstArrivals(mission));

test('m15: crates and radio', () => assertMissionSchedule(mission, [['roshni', 60], ['gussa', 140], ['tiranga', 210]], [1, 135]));

test('m15: strings', () => assertMissionStrings(mission.id));
