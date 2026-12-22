import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMissionRecord } from './mission-world.ts';

const mission = missionById(14);

test('m14: record matches design', () => assertMissionRecord(mission));
