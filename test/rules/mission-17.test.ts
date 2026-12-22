import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertLastTargetWins, assertMapFair, assertMissionRecord } from './mission-world.ts';

const mission = missionById(17);

test('m17: record matches design', () => assertMissionRecord(mission));

test('m17: map is fair', () => assertMapFair(mission));

test('m17: goal', () => assertLastTargetWins(mission));
