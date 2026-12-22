import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMapFair, assertMissionRecord } from './mission-world.ts';

const mission = missionById(10);

test('m10: record matches design', () => assertMissionRecord(mission));

test('m10: map is fair', () => assertMapFair(mission));
