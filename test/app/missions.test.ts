import assert from 'node:assert/strict';
import { test } from 'node:test';
import { missionBlocks } from '../../src/app/missions.ts';
import { ENDLESS } from '../../src/core/data/missions.ts';

test('missions: two blocks of ten', () => {
  const [first, second] = missionBlocks();
  assert.deepEqual(first, Array.from({ length: 10 }, (_, index) => index + 1));
  assert.deepEqual(second, Array.from({ length: 10 }, (_, index) => index + 11));
  assert.ok(![...first, ...second].includes(ENDLESS.id));
  assert.ok(Object.isFrozen(first) && Object.isFrozen(second));
});
