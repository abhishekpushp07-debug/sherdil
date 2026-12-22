import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertClearWeather, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertRescueCarrying } from './mission-world.ts';

const mission = missionById(4);

test('m4: record matches design', () => assertMissionRecord(mission));

test('m4: map is fair', () => assertMapFair(mission));

test('m4: goal', () => assertRescueCarrying(mission));

test('m4: weather', () => assertClearWeather(mission));

test('m4: first arrivals', () => assertFirstArrivals(mission));

test('m4: crates and radio', () => assertMissionSchedule(mission, [['gussa', 60], ['tiranga', 150]], [1, 120]));

test('m4: strings', () => assertMissionStrings(mission.id));
