import assert from 'node:assert/strict';
import { test } from 'node:test';
import shop from '../../design/shop.json' with { type: 'json' };
import { ITEMS } from '../../src/app/shop.ts';

test('shop: 26 items with unique ids', () => {
  assert.equal(ITEMS.length, 26);
  assert.equal(new Set(ITEMS.map(item => item.id)).size, ITEMS.length);
  const rows = Object.entries(shop).flatMap(([tab, rows]) =>
    rows.map(({ id, name, coins, stars }) => ({ id: tab + ':' + id, tab, rowId: id, name, coins, stars })));
  assert.deepEqual(ITEMS, rows);
});
