import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertDeliveryKeepsProgress, assertMapFair, assertMissionRecord } from './mission-world.ts';

const mission = missionById(12);

test('m12: record matches design', () => assertMissionRecord(mission));

test('m12: map is fair', () => assertMapFair(mission));

test('m12: goal', () => assertDeliveryKeepsProgress(mission));
