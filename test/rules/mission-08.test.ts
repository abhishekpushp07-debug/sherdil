import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertBlizzard, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertSurvivalClock } from './mission-world.ts';
import { vision } from '../../src/core/combat.ts';

const mission = missionById(8);

test('m8: record matches design', () => assertMissionRecord(mission));

test('m8: map is fair', () => assertMapFair(mission));

test('m8: goal', () => assertSurvivalClock(mission, 300));

test('m8: weather', () => assertBlizzard(mission, { playerSpeed: 0.75, enemySpeed: 0.7, vision: 300 }));

test('m8: first arrivals', () => assertFirstArrivals(mission));

test('m8: crates and radio', () => assertMissionSchedule(mission, [['gussa', 120], ['tiranga', 220]], [1, 150]));

test('m8: strings', () => assertMissionStrings(mission.id));
