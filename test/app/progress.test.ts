import assert from 'node:assert/strict';
import { test } from 'node:test';
import { totalStars, unlocked, wonIds } from '../../src/app/progress.ts';
import { ENDLESS } from '../../src/core/data/missions.ts';

test('story missions unlock after a win on the previous mission', () => {
  const save = { stars: { 1: 0 } };
  assert.equal(unlocked(save, 1), true);
  assert.equal(unlocked(save, 2), false);
  assert.equal(unlocked(save, ENDLESS.id), false);

  const progressed = { stars: { 1: 1, 9: 3, 10: 2 } };
  assert.equal(unlocked(progressed, 2), true);
  assert.equal(unlocked(progressed, 3), false);
  assert.equal(unlocked(progressed, 11), true);
  assert.equal(unlocked(progressed, ENDLESS.id), true);
  assert.equal(unlocked({ stars: { 20: 3 } }, ENDLESS.id), false);
});

test('progress reads ignore Endless and unknown mission ids', () => {
  const save = { stars: { 1: 2, 2: 0, 3: 3, [ENDLESS.id]: 3, 22: 2, 0: 3, 1.5: 1 } };
  assert.deepEqual(wonIds(save), [1, 3]);
  assert.equal(totalStars(save), 5);
  assert.equal(unlocked(save, 22), false);
  assert.equal(unlocked(save, 0), false);
  assert.equal(unlocked(save, 1.5), false);
});
