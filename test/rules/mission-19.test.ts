import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertRockfall, assertShelling, assertSummitCrossing } from './mission-world.ts';

const mission = missionById(19);

test('m19: record matches design', () => assertMissionRecord(mission));

test('m19: map is fair', () => assertMapFair(mission));

test('m19: goal', () => assertSummitCrossing(mission));

test('m19: weather', () => {
  assertShelling(mission, { every: 8, count: 1, radius: 74, damage: 20, fuse: 1.6 });
  assertRockfall(mission, { every: 1.9, damage: 20, speed: 215 });
});

test('m19: first arrivals', () => assertFirstArrivals(mission));

test('m19: crates and radio', () => assertMissionSchedule(mission, [['hawai', 50], ['gussa', 130], ['tiranga', 210]], [1, 150]));

test('m19: strings', () => assertMissionStrings(mission.id));
