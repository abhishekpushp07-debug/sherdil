import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertBlizzard, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertRescueCarrying } from './mission-world.ts';

const mission = missionById(14);

test('m14: record matches design', () => assertMissionRecord(mission));

test('m14: map is fair', () => assertMapFair(mission));

test('m14: goal', () => assertRescueCarrying(mission));

test('m14: weather', () => assertBlizzard(mission, { playerSpeed: 0.92, enemySpeed: 0.75, vision: 360 }));

test('m14: first arrivals', () => assertFirstArrivals(mission));

test('m14: crates and radio', () => assertMissionSchedule(mission, [['gussa', 70], ['tiranga', 160], ['hawai', 260]], [1, 180]));

test('m14: strings', () => assertMissionStrings(mission.id));
