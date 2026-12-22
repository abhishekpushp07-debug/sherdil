import assert from 'node:assert/strict';
import { test } from 'node:test';
import shop from '../../design/shop.json' with { type: 'json' };
import { newSave } from '../../src/app/save.ts';
import { buy, ITEMS, itemState, totalStars } from '../../src/app/shop.ts';

test('shop: 26 items with unique ids', () => {
  assert.equal(ITEMS.length, 26);
  assert.equal(new Set(ITEMS.map(item => item.id)).size, ITEMS.length);
  const rows = Object.entries(shop).flatMap(([tab, rows]) =>
    rows.map(({ id, name, coins, stars }) => ({ id: tab + ':' + id, tab, rowId: id, name, coins, stars })));
  assert.deepEqual(ITEMS, rows);
});

test('shop: item state covers five cases', () => {
  const save = newSave();
  save.coins = 500;
  save.stars = { 1: 3, 4: 3, 5: 2, 20: 2, 21: 3 };
  assert.equal(totalStars(save), 10);
  assert.equal(itemState(save, 'guns:steel').kind, 'worn');
  save.owned.guns = ['sand'];
  save.wearing.gun = 'sand';
  assert.equal(itemState(save, 'guns:steel').kind, 'owned');
  assert.equal(itemState(save, 'uniforms:snow').kind, 'buyable');
  assert.equal(itemState(save, 'uniforms:patch').kind, 'buyable');
  assert.equal(itemState(save, 'helmets:goggles').kind, 'no-coins');
  assert.equal(itemState(save, 'helmets:gold').kind, 'need-stars');
});

test('shop: buy takes coins and owns the item', () => {
  const save = newSave();
  save.coins = 1000;
  const before = structuredClone(save);
  const result = buy(save, 'guns:snow');
  assert.equal(result.kind, 'ok');
  assert.equal(result.save.coins, 500);
  assert.deepEqual(result.save.owned.guns, ['steel', 'snow']);
  assert.deepEqual(result.save.owned.uniforms, ['jungle']);
  assert.equal(itemState(result.save, 'guns:snow').kind, 'owned');
  assert.equal(itemState(result.save, 'uniforms:snow').kind, 'buyable');
  assert.deepEqual(save, before);
});
