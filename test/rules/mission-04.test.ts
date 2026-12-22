import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMapFair, assertMissionRecord } from './mission-world.ts';

const mission = missionById(4);

test('m4: record matches design', () => assertMissionRecord(mission));

test('m4: map is fair', () => assertMapFair(mission));
