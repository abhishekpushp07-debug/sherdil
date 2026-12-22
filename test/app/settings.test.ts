import assert from 'node:assert/strict';
import { test } from 'node:test';
import { STRINGS } from '../../src/core/data/strings.ts';

test('settings strings: three languages', () => {
  const keys = [
    'settings.on', 'settings.off', 'settings.credits', 'settings.reset', 'settings.reset.ask',
    'menu.yes', 'menu.no', 'settings.version', 'settings.player', 'settings.guest', 'settings.privacy.soon',
    'credits.respect',
  ];
  for (const key of keys) {
    const row = STRINGS[key];
    assert.equal(row?.length, 3, key);
    assert.ok(row?.every(line => line.trim().length > 0), key);
  }
});
