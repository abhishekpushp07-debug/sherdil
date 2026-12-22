import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMapFair, assertMissionRecord, assertSurvivalClock } from './mission-world.ts';

const mission = missionById(8);

test('m8: record matches design', () => assertMissionRecord(mission));

test('m8: map is fair', () => assertMapFair(mission));

test('m8: goal', () => assertSurvivalClock(mission, 300));
