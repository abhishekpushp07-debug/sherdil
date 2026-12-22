import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertBridgeGrace, assertFirstArrivals, assertMapFair, assertMarch, assertMissionRecord, assertMissionSchedule, assertMissionStrings } from './mission-world.ts';

const mission = missionById(6);

test('m6: record matches design', () => assertMissionRecord(mission));

test('m6: map is fair', () => assertMapFair(mission));

test('m6: goal', () => assertBridgeGrace(mission));

test('m6: weather', () => assertMarch(mission));

test('m6: first arrivals', () => assertFirstArrivals(mission));

test('m6: crates and radio', () => assertMissionSchedule(mission, [['gussa', 100], ['hawai', 170]], [1, 105]));

test('m6: strings', () => assertMissionStrings(mission.id));
