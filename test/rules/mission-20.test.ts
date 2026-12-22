import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMapFair, assertMissionRecord } from './mission-world.ts';

const mission = missionById(20);

test('m20: record matches design', () => assertMissionRecord(mission));

test('m20: map is fair', () => assertMapFair(mission));
