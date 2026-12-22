import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, assertSurvivalClock, still, worldWithoutWaves } from './mission-world.ts';
import assert from 'node:assert/strict';
import { DT } from '../../src/core/data/arsenal.ts';
import { step } from '../../src/core/sim.ts';

const mission = missionById(7);

test('m7: record matches design', () => assertMissionRecord(mission));

test('m7: map is fair', () => assertMapFair(mission));

test('m7: goal', () => assertSurvivalClock(mission, 240));

test('m7: weather', () => {
  const w = worldWithoutWaves(mission);
  assert.deepEqual(w.m.modifiers.shelling, { every: 3.5, count: 2, radius: 78, damage: 24, fuse: 1.5 });
  let warned = false;
  for (let tick = 0; tick < 12 / DT; tick++) {
    step(w, still);
    warned ||= w.blasts.some(({ side, tag }) => side === 'them' && tag === 'shell');
  }
  assert.equal(w.tick, 12 / DT);
  assert.ok(warned);
});

test('m7: first arrivals', () => assertFirstArrivals(mission));

test('m7: crates and radio', () => assertMissionSchedule(mission, [['tiranga', 130]], [1, 120]));

test('m7: strings', () => assertMissionStrings(mission.id));
