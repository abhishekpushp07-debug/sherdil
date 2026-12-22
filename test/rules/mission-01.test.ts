import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DT } from '../../src/core/data/arsenal.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { step } from '../../src/core/sim.ts';
import type { PickupKind } from '../../src/core/types.ts';
import { assertClearWeather, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionStrings, still, worldWithoutWaves } from './mission-world.ts';

const mission = missionById(1);

test('m1: record matches design', () => assertMissionRecord(mission));

test('m1: map is fair', () => assertMapFair(mission));

test('m1: goal', () => {
  const w = worldWithoutWaves(mission);
  const lastTick = Math.round(180 / DT);
  for (let i = 1; i < lastTick; i++) step(w, still);
  assert.equal(w.tick, lastTick - 1);
  assert.equal(w.status, 'playing');
  step(w, still);
  assert.equal(w.tick, lastTick);
  assert.equal(w.status, 'won');
  assert.ok(w.events.some(event => event.type === 'end' && event.won));
});

test('m1: weather', () => assertClearWeather(mission));

test('m1: first arrivals', () => assertFirstArrivals(mission));

test('m1: crates and radio', () => {
  const w = worldWithoutWaves(mission);
  const seen = new Set(w.pickups);
  const crates: { kind: PickupKind; at: number }[] = [];
  const radio: { key: string; at: number }[] = [];
  const deadline = Math.round(111 / DT);
  for (let tick = 1; tick <= deadline; tick++) {
    step(w, still);
    for (const pickup of w.pickups) {
      if (pickup.kind === 'josh' || seen.has(pickup)) continue;
      seen.add(pickup);
      crates.push({ kind: pickup.kind, at: w.tick });
    }
    for (const event of w.events) if (event.type === 'radio') radio.push({ key: event.key, at: w.tick });
  }
  assert.equal(w.tick, deadline);
  assert.equal(crates.length, 1);
  assert.equal(crates[0]?.kind, 'gussa');
  assert.ok(Math.abs(crates[0]!.at - Math.round(110 / DT)) <= 1);
  assert.deepEqual(radio.map(({ key }) => key), ['m1.start', 'm1.mid']);
  assert.ok(Math.abs(radio[0]!.at - Math.round(1 / DT)) <= 1);
  assert.ok(Math.abs(radio[1]!.at - Math.round(90 / DT)) <= 1);
});

test('m1: strings', () => assertMissionStrings(mission.id));
