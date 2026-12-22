import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SCREENS } from '../../src/app/screens.ts';
import { STRINGS } from '../../src/core/data/strings.ts';

test('pause: strings in three languages', () => {
  for (const key of ['pause.title', 'pause.resume', 'pause.restart', 'pause.leave', 'pause.ask', 'pause.yes', 'pause.no']) {
    const row = STRINGS[key];
    assert.equal(row?.length, 3, key);
    assert.ok(row?.every(line => line.trim().length > 0), key);
  }
});

test('pause: design list uses keys', () => {
  const pause = SCREENS.find(({ id }) => id === 'pause');
  assert.ok(pause);
  const labels = pause.elements.filter(({ kind }) => kind === 'text' || kind === 'button').map(({ content }) => content);
  assert.deepEqual(labels, ['pause.title', 'pause.resume', 'pause.restart', 'pause.leave']);
  for (const label of labels) assert.ok(Object.hasOwn(STRINGS, label), label);
});
