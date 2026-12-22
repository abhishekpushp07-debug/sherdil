import assert from 'node:assert/strict';
import { test } from 'node:test';
import { STRINGS } from '../../src/core/data/strings.ts';

test('shop: words exist in three languages', () => {
  const keys = ['uniforms', 'guns', 'helmets', 'buy', 'take', 'wear', 'worn', 'owned',
    'confirm', 'cancel', 'noCoins', 'needStars'];
  for (const key of keys) {
    const row = STRINGS[`shop.${key}`];
    assert.ok(row, key);
    assert.equal(row.length, 3, key);
    assert.ok(row.every(value => !!value.trim() && value.length <= 20), key);
    assert.match(row[1], /\p{Script=Devanagari}/u, key);
  }
});
