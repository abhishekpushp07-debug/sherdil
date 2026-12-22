import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertBridgeGrace, assertFirstArrivals, assertMapFair, assertMarch, assertMissionRecord, assertMissionSchedule, assertMissionStrings } from './mission-world.ts';

const mission = missionById(16);

test('m16: record matches design', () => assertMissionRecord(mission));

test('m16: map is fair', () => assertMapFair(mission));

test('m16: goal', () => assertBridgeGrace(mission));

test('m16: weather', () => assertMarch(mission));

test('m16: first arrivals', () => assertFirstArrivals(mission));

test('m16: crates and radio', () => assertMissionSchedule(mission, [['gussa', 80], ['hawai', 160], ['tiranga', 230]], [1, 135]));

test('m16: strings', () => assertMissionStrings(mission.id));
