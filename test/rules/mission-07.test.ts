import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMapFair, assertMissionRecord, assertSurvivalClock } from './mission-world.ts';

const mission = missionById(7);

test('m7: record matches design', () => assertMissionRecord(mission));

test('m7: map is fair', () => assertMapFair(mission));

test('m7: goal', () => assertSurvivalClock(mission, 240));
