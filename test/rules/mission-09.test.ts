import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertRockfall, assertSummitCrossing } from './mission-world.ts';

const mission = missionById(9);

test('m9: record matches design', () => assertMissionRecord(mission));

test('m9: map is fair', () => assertMapFair(mission));

test('m9: goal', () => assertSummitCrossing(mission));

test('m9: weather', () => assertRockfall(mission, { every: 2, damage: 22, speed: 200 }));

test('m9: first arrivals', () => assertFirstArrivals(mission));

test('m9: crates and radio', () => assertMissionSchedule(mission, [['hawai', 60], ['gussa', 150]], [1, 120]));

test('m9: strings', () => assertMissionStrings(mission.id));
