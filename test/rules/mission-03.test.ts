import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMapFair, assertMissionRecord } from './mission-world.ts';

const mission = missionById(3);

test('m3: record matches design', () => assertMissionRecord(mission));

test('m3: map is fair', () => assertMapFair(mission));
