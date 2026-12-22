import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMapFair, assertMissionRecord, assertSurvivalClock } from './mission-world.ts';

const mission = missionById(15);

test('m15: record matches design', () => assertMissionRecord(mission));

test('m15: map is fair', () => assertMapFair(mission));

test('m15: goal', () => assertSurvivalClock(mission, 270));
