import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, still, worldWithoutWaves } from './mission-world.ts';
import assert from 'node:assert/strict';
import { DT, PLAYER } from '../../src/core/data/arsenal.ts';
import { step } from '../../src/core/sim.ts';

const mission = missionById(9);

test('m9: record matches design', () => assertMissionRecord(mission));

test('m9: map is fair', () => assertMapFair(mission));

test('m9: goal', () => {
  const w = worldWithoutWaves(mission);
  const goal = w.m.objective;
  assert.equal(goal.kind, 'climb');
  w.p.pos.y = goal.summitY + PLAYER.speed * goal.speed * DT / 2;
  assert.equal(w.status, 'playing');
  step(w, { mx: 0, my: -1, pick: -1 });
  assert.ok(w.p.pos.y < goal.summitY);
  assert.equal(w.status, 'won');
});

test('m9: weather', () => {
  const w = worldWithoutWaves(mission);
  assert.deepEqual(w.m.modifiers.rockfall, { every: 2, damage: 22, speed: 200 });
  let rocks = false;
  for (let tick = 0; tick < 10 / DT; tick++) {
    step(w, still);
    rocks ||= w.shots.some(({ side }) => side === 'rock');
  }
  assert.equal(w.tick, 10 / DT);
  assert.ok(rocks);
});

test('m9: first arrivals', () => assertFirstArrivals(mission));

test('m9: crates and radio', () => assertMissionSchedule(mission, [['hawai', 60], ['gussa', 150]], [1, 120]));

test('m9: strings', () => assertMissionStrings(mission.id));
