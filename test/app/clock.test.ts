import assert from 'node:assert/strict';
import { test } from 'node:test';
import { todayIst } from '../../src/platform/clock.ts';

test('clock: India date', () => {
  const noonUtc = Date.UTC(2026, 0, 6, 12);
  assert.equal(todayIst(noonUtc), '2026-01-06');
});
