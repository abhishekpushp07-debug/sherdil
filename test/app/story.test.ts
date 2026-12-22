import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { setFor, STORY_SETS } from '../../src/app/story.ts';
import { STILL_KEYS } from '../../src/render/stills.ts';

test('story sets: sizes', () => {
  const sets = Object.values(STORY_SETS);
  assert.deepEqual(sets.map(cards => cards.length), [6, 3, 1, 1]);
  assert.deepEqual(sets.flat(), [...STILL_KEYS]);
  assert.ok(Object.isFrozen(STORY_SETS));
  assert.ok(sets.every(cards => Object.isFrozen(cards)));
});

test('story when: first play', () => {
  const save = newSave();
  assert.equal(setFor({ kind: 'play', mission: 1 }, save), 'intro');
  assert.deepEqual(save.seen, []);
  assert.equal(setFor({ kind: 'play', mission: 12 }, { ...save, stars: { 11: 1 } }), 'intro');
});
