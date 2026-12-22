import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMapFair, assertMissionRecord } from './mission-world.ts';

const mission = missionById(14);

test('m14: record matches design', () => assertMissionRecord(mission));

test('m14: map is fair', () => assertMapFair(mission));
