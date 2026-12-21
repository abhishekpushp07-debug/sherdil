import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fingerprint, runMission } from '../../src/core/run.ts';

const replay = (id: number) => fingerprint(runMission(id, 2024).world);

test('repeat: every mission repeats itself', () => {
  for (let id = 1; id <= 10; id++) {
    const first = replay(id);
    assert.equal(replay(id), first, `mission ${id}`);
  }
});
