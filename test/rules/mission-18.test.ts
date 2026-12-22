import assert from 'node:assert/strict';
import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertBlizzard, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertNightVision, assertSurvivalClock } from './mission-world.ts';

const mission = missionById(18);

test('m18: record matches design', () => assertMissionRecord(mission));

test('m18: map is fair', () => {
  // This non-solid patch clips four pixels over the west edge.
  const clippedIce = mission.obstacles.find(({ kind, pos }) => kind === 'ice' && pos.x === 80 && pos.y === 217);
  assert.equal(clippedIce?.r, 84);
  assertMapFair(mission, clippedIce);
});

test('m18: goal', () => assertSurvivalClock(mission, 300));

test('m18: weather', () => {
  const night = { vision: 280, flareEvery: 28, flareFor: 7 };
  assertNightVision(mission, night);
  // Lifting night alone restores the full range, while the actual storm caps it at 280.
  assertNightVision({ ...mission, modifiers: { ...mission.modifiers, blizzard: null } }, night);
  assertBlizzard(mission, { playerSpeed: 0.78, enemySpeed: 0.72, vision: 280 });
});

test('m18: first arrivals', () => assertFirstArrivals(mission));

test('m18: crates and radio', () => assertMissionSchedule(mission, [['roshni', 80], ['gussa', 150], ['tiranga', 230]], [1, 150]));

test('m18: strings', () => assertMissionStrings(mission.id));
