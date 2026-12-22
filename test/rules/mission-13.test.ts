import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertClearWeather, assertFirstArrivals, assertLastTargetWins, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings } from './mission-world.ts';

const mission = missionById(13);

test('m13: record matches design', () => assertMissionRecord(mission));

test('m13: map is fair', () => assertMapFair(mission));

test('m13: goal', () => assertLastTargetWins(mission));

test('m13: weather', () => assertClearWeather(mission));

test('m13: first arrivals', () => assertFirstArrivals(mission));

test('m13: crates and radio', () => assertMissionSchedule(mission, [['gussa', 90], ['hawai', 180]], [1, 140]));

test('m13: strings', () => assertMissionStrings(mission.id));
