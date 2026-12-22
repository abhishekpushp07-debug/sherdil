import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertMapFair, assertMissionRecord, still, worldWithoutWaves } from './mission-world.ts';
import assert from 'node:assert/strict';
import { DT } from '../../src/core/data/arsenal.ts';
import { step } from '../../src/core/sim.ts';

const mission = missionById(6);

test('m6: record matches design', () => assertMissionRecord(mission));

test('m6: map is fair', () => assertMapFair(mission));

test('m6: goal', () => {
  const w = worldWithoutWaves(mission);
  const goal = w.m.objective;
  assert.equal(goal.kind, 'hold');
  for (let tick = 0; tick < 120 && w.p.pos.y >= goal.zone.y; tick++) {
    step(w, { mx: 0, my: -1, pick: -1 });
  }
  assert.ok(w.p.pos.y < goal.zone.y);
  assert.equal(w.status, 'playing');
  const grace = Math.round(goal.graceSeconds / DT);
  for (let tick = 1; tick < grace; tick++) step(w, still);
  assert.equal(w.status, 'playing');
  for (let tick = 0; tick < 2 && w.status === 'playing'; tick++) step(w, still);
  assert.equal(w.status, 'lost');
  assert.ok(w.goal.outside > goal.graceSeconds);
  assert.equal(w.goal.leaks, 0);
});
