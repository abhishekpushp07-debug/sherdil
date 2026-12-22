import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertDeliveryKeepsProgress, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertNightVision } from './mission-world.ts';

const mission = missionById(12);

test('m12: record matches design', () => assertMissionRecord(mission));

test('m12: map is fair', () => assertMapFair(mission));

test('m12: goal', () => assertDeliveryKeepsProgress(mission));

test('m12: weather', () => assertNightVision(mission, { vision: 260, flareEvery: 30, flareFor: 6 }));

test('m12: first arrivals', () => assertFirstArrivals(mission));

test('m12: crates and radio', () => assertMissionSchedule(mission, [['roshni', 60], ['tiranga', 150]], [1, 110]));

test('m12: strings', () => assertMissionStrings(mission.id));
