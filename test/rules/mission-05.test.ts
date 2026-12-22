import { test } from 'node:test';

import { missionById } from '../../src/core/data/missions.ts';
import { assertMapFair, assertMissionRecord, assertSurvivalClock } from './mission-world.ts';

const mission = missionById(5);

test('m5: record matches design', () => assertMissionRecord(mission));

test('m5: map is fair', () => assertMapFair(mission));

test('m5: goal', () => assertSurvivalClock(mission, 240));
