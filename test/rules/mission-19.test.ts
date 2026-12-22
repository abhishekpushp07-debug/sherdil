import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMapFair, assertMissionRecord, assertSummitCrossing } from './mission-world.ts';

const mission = missionById(19);

test('m19: record matches design', () => assertMissionRecord(mission));

test('m19: map is fair', () => assertMapFair(mission));

test('m19: goal', () => assertSummitCrossing(mission));
