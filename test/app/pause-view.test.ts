import assert from 'node:assert/strict';
import { test } from 'node:test';
import { STRINGS } from '../../src/core/data/strings.ts';

test('pause: strings in three languages', () => {
  for (const key of ['pause.title', 'pause.resume', 'pause.restart', 'pause.leave', 'pause.ask', 'pause.yes', 'pause.no']) {
    const row = STRINGS[key];
    assert.equal(row?.length, 3, key);
    assert.ok(row?.every(line => line.trim().length > 0), key);
  }
});
