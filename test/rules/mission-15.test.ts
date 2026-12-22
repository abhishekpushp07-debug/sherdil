import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMissionRecord } from './mission-world.ts';

const mission = missionById(15);

test('m15: record matches design', () => assertMissionRecord(mission));
