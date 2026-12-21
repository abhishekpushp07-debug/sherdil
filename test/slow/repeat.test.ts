import assert from 'node:assert/strict';
import { test } from 'node:test';
import { ENDLESS, MISSIONS } from '../../src/core/data/missions.ts';
import { fingerprint, runMission } from '../../src/core/run.ts';

const replay = (id: number) => fingerprint(runMission(id, 2024).world);

test('repeat: every mission repeats itself', () => {
  const order = [...MISSIONS, ENDLESS];
  const first = new Map<number, string>();
  for (const { id } of order) first.set(id, replay(id));
  for (const { id } of order.reverse()) {
    assert.equal(replay(id), first.get(id), `mission ${id}`);
  }
});
