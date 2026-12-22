import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMapFair, assertMissionRecord } from './mission-world.ts';

const mission = missionById(13);

test('m13: record matches design', () => assertMissionRecord(mission));

test('m13: map is fair', () => assertMapFair(mission));
