import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertClearWeather, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertSurvivalClock } from './mission-world.ts';

const mission = missionById(11);

test('m11: record matches design', () => assertMissionRecord(mission));

test('m11: map is fair', () => assertMapFair(mission));

test('m11: goal', () => assertSurvivalClock(mission, 240));

test('m11: weather', () => assertClearWeather(mission));

test('m11: first arrivals', () => assertFirstArrivals(mission));

test('m11: crates and radio', () => assertMissionSchedule(mission, [['gussa', 100], ['hawai', 180]], [1, 120]));

test('m11: strings', () => assertMissionStrings(mission.id));
