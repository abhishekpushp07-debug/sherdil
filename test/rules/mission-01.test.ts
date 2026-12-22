import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertClearWeather, assertFirstArrivals, assertMissionSchedule, assertMapFair, assertMissionRecord, assertMissionStrings, assertSurvivalClock } from './mission-world.ts';

const mission = missionById(1);

test('m1: record matches design', () => assertMissionRecord(mission));

test('m1: map is fair', () => assertMapFair(mission));

test('m1: goal', () => assertSurvivalClock(mission, 180));

test('m1: weather', () => assertClearWeather(mission));

test('m1: first arrivals', () => assertFirstArrivals(mission));

test('m1: crates and radio', () => assertMissionSchedule(mission, [['gussa', 110]], [1, 90]));

test('m1: strings', () => assertMissionStrings(mission.id));
