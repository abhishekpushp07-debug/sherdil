import assert from 'node:assert/strict';
import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMapFair, assertMissionRecord, assertSurvivalClock } from './mission-world.ts';

const mission = missionById(18);

test('m18: record matches design', () => assertMissionRecord(mission));

test('m18: map is fair', () => {
  // This non-solid patch clips four pixels over the west edge.
  const clippedIce = mission.obstacles.find(({ kind, pos }) => kind === 'ice' && pos.x === 80 && pos.y === 217);
  assert.equal(clippedIce?.r, 84);
  assertMapFair(mission, clippedIce);
});

test('m18: goal', () => assertSurvivalClock(mission, 300));
