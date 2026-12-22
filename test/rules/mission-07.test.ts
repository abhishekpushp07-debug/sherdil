import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertShelling, assertSurvivalClock } from './mission-world.ts';

const mission = missionById(7);

test('m7: record matches design', () => assertMissionRecord(mission));

test('m7: map is fair', () => assertMapFair(mission));

test('m7: goal', () => assertSurvivalClock(mission, 240));

test('m7: weather', () => assertShelling(mission, { every: 3.5, count: 2, radius: 78, damage: 24, fuse: 1.5 }));

test('m7: first arrivals', () => assertFirstArrivals(mission));

test('m7: crates and radio', () => assertMissionSchedule(mission, [['tiranga', 130]], [1, 120]));

test('m7: strings', () => assertMissionStrings(mission.id));
