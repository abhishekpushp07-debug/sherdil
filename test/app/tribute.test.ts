import assert from 'node:assert/strict';
import { test } from 'node:test';
import { canLeave, TRIBUTE_MS } from '../../src/app/tribute.ts';

test('tribute: 3 s minimum', () => {
  const openedAt = 5000;
  assert.equal(TRIBUTE_MS, 3000);
  for (const [elapsed, allowed] of [[0, false], [2999, false], [3000, true], [60000, true]] as const) {
    assert.equal(canLeave(openedAt, openedAt + elapsed), allowed);
  }
  assert.equal(canLeave(openedAt, openedAt - 1), false);
  assert.equal(canLeave(openedAt, Infinity), false);
  assert.equal(canLeave(NaN, openedAt + TRIBUTE_MS), false);
});
