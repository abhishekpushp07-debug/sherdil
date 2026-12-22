import assert from 'node:assert/strict';
import { test } from 'node:test';
import { STRINGS } from '../../src/core/data/strings.ts';

test('records words: every new key has three languages', () => {
  const keys = [
    'tab.time', 'tab.kills', 'tab.endless', 'tab.stars', 'week', 'allTime', 'yourRow',
    'loading', 'noRows', 'offline', 'offlineFrom', 'rank', 'player', 'nameEdit', 'nameLength', 'nameNotAllowed',
  ];
  for (const key of keys) {
    const row = STRINGS[`records.${key}`];
    assert.ok(row, key);
    assert.equal(row.length, 3, key);
    assert.ok(row.every(label => label.trim().length > 0), key);
    assert.match(row[1], /\p{Script=Devanagari}/u, key);
    if (key.startsWith('tab.')) assert.ok(row.every(label => !label.includes(' ') && label.length <= 10), key);
  }
});
