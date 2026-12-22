import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertFirstArrivals, assertLastTargetWins, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertShelling } from './mission-world.ts';

const mission = missionById(17);

test('m17: record matches design', () => assertMissionRecord(mission));

test('m17: map is fair', () => assertMapFair(mission));

test('m17: goal', () => assertLastTargetWins(mission));

test('m17: weather', () => assertShelling(mission, { every: 4, count: 2, radius: 76, damage: 24, fuse: 1.6 }));

test('m17: first arrivals', () => assertFirstArrivals(mission));

test('m17: crates and radio', () => assertMissionSchedule(mission, [['gussa', 80], ['tiranga', 170]], [1, 130]));

test('m17: strings', () => assertMissionStrings(mission.id));
