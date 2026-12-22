import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertClearWeather, assertFirstArrivals, assertLastTargetWins, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings } from './mission-world.ts';

const mission = missionById(3);

test('m3: record matches design', () => assertMissionRecord(mission));

test('m3: map is fair', () => assertMapFair(mission));

test('m3: goal', () => assertLastTargetWins(mission));

test('m3: weather', () => assertClearWeather(mission));

test('m3: first arrivals', () => assertFirstArrivals(mission));

test('m3: crates and radio', () => assertMissionSchedule(mission, [['gussa', 120]], [1, 100]));

test('m3: strings', () => assertMissionStrings(mission.id));
