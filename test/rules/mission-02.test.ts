import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertClearWeather, assertDeliveryKeepsProgress, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings } from './mission-world.ts';

const mission = missionById(2);

test('m2: record matches design', () => assertMissionRecord(mission));

test('m2: map is fair', () => assertMapFair(mission));

test('m2: goal', () => assertDeliveryKeepsProgress(mission));

test('m2: weather', () => assertClearWeather(mission));

test('m2: first arrivals', () => assertFirstArrivals(mission));

test('m2: crates and radio', () => assertMissionSchedule(mission, [['hawai', 90]], [1, 75]));

test('m2: strings', () => assertMissionStrings(mission.id));
