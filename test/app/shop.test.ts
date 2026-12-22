import assert from 'node:assert/strict';
import { test } from 'node:test';
import shop from '../../design/shop.json' with { type: 'json' };
import { memoryStorage } from '../../src/platform/storage.ts';
import { loadSave, newSave, SAVE_KEY, type Save, writeSave } from '../../src/app/save.ts';
import { buy, ITEMS, itemState, totalStars, wear } from '../../src/app/shop.ts';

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

test('shop: star gate at exactly the number', () => {
  const save = newSave();
  save.coins = 317;
  save.stars = { 1: 3, 2: 3, 3: 3 };
  assert.deepEqual(buy(save, 'uniforms:patch'), { kind: 'need-stars' });
  save.stars[4] = 1;
  const before = structuredClone(save);
  const result = buy(save, 'uniforms:patch');
  assert.equal(result.kind, 'ok');
  assert.deepEqual(result.save.owned.uniforms, ['jungle', 'patch']);
  assert.deepEqual(result.save.stars, before.stars);
  assert.equal(result.save.coins, before.coins);
  assert.deepEqual(save, before);
});

test('shop: wear refuses an item not owned', () => {
  const save = newSave();
  save.coins = 500;
  assert.deepEqual(wear(save, 'uniforms:snow'), { kind: 'not-owned' });
  assert.equal(wear(save, 'uniforms:jungle').kind, 'ok');
  const paid = buy(save, 'uniforms:snow');
  assert.equal(paid.kind, 'ok');
  const worn = wear(paid.save, 'uniforms:snow');
  assert.equal(worn.kind, 'ok');
  assert.deepEqual(worn.save.wearing, { uniform: 'snow', helmet: 'standard', gun: 'steel' });
  assert.equal(paid.save.wearing.uniform, 'jungle');
  assert.deepEqual(wear(paid.save, 'guns:snow'), { kind: 'not-owned' });
});

test('shop: owned and worn survive a reload', () => {
  const now = '2026-05-12T00:00:00.000Z';
  const storage = memoryStorage();
  let save = newSave();
  save.coins = 1500;
  for (const id of ['uniforms:snow', 'guns:snow', 'helmets:net']) {
    const paid = buy(save, id);
    assert.equal(paid.kind, 'ok');
    const worn = wear(paid.save, id);
    assert.equal(worn.kind, 'ok');
    save = worn.save;
  }
  assert.equal(writeSave(storage, save, now).kind, 'ok');
  assert.deepEqual(loadSave(storage, now), { kind: 'ok', save });

  const wearing = { uniform: 'desert', gun: 'olive', helmet: 'gold' };
  storage.set(SAVE_KEY, JSON.stringify({ ...save, wearing }));
  const repaired = loadSave(storage, now);
  assert.equal(repaired.kind, 'ok');
  assert.deepEqual(repaired.save.wearing, newSave().wearing);
  assert.deepEqual(repaired.save.owned, {
    uniforms: ['jungle', 'snow'], guns: ['steel', 'snow'], helmets: ['standard', 'net'],
  });
  assert.equal(repaired.save.coins, 100);
});

test('shop: second buy is refused', () => {
  for (const balance of [400, 800]) {
    const paid = buy({ ...newSave(), coins: balance }, 'helmets:net');
    assert.equal(paid.kind, 'ok');
    const before = structuredClone(paid.save);
    assert.deepEqual(buy(paid.save, 'helmets:net'), { kind: 'owned' });
    assert.deepEqual(paid.save, before);
    assert.deepEqual(paid.save.owned.helmets, ['standard', 'net']);
    assert.equal(paid.save.coins, balance - 400);
    const worn = wear(paid.save, 'helmets:net');
    assert.equal(worn.kind, 'ok');
    assert.deepEqual(buy(worn.save, 'helmets:net'), { kind: 'owned' });
  }
});

test('shop: one coin short is refused', () => {
  const save = newSave();
  for (const coins of [499, -2, 500.5, NaN, Infinity, Number.MAX_SAFE_INTEGER + 1]) {
    const short = { ...save, coins };
    const before = structuredClone(short);
    assert.deepEqual(buy(short, 'uniforms:snow'), { kind: 'no-coins' });
    assert.equal(itemState(short, 'uniforms:snow').kind, 'no-coins');
    assert.deepEqual(short, before);
  }
  const exact = buy({ ...save, coins: 500 }, 'uniforms:snow');
  assert.equal(exact.kind, 'ok');
  assert.equal(exact.save.coins, 0);
});

test('shop: all 26 items can be had', () => {
  let save = newSave();
  save.coins = 50000;
  for (let mission = 1; mission <= 20; mission++) save.stars[mission] = 3;
  assert.equal(ITEMS.length, 26);
  const slot = { uniforms: 'uniform', guns: 'gun', helmets: 'helmet' } as const;
  for (const { id, coins, stars, tab, rowId } of ITEMS) {
    const before = save.coins;
    const paid = buy(save, id);
    if (coins || stars) {
      assert.equal(paid.kind, 'ok', id);
      save = paid.save;
      assert.equal(buy(newSave(), id).kind, coins ? 'no-coins' : 'need-stars', id);
    } else {
      assert.equal(paid.kind, 'owned', id);
      assert.equal(wear(newSave(), id).kind, 'ok', id);
    }
    assert.equal(save.coins, before - coins, id);
    assert.equal(totalStars(save), 60, id);
    assert.ok(save.owned[tab].includes(rowId), id);
    const worn = wear(save, id);
    assert.equal(worn.kind, 'ok', id);
    save = worn.save;
    assert.equal(save.wearing[slot[tab]], rowId, id);
    assert.equal(itemState(save, id).kind, 'worn', id);
  }
});

test('shop: unknown id and empty save are safe', () => {
  const save = newSave();
  for (const id of ['', 'guns:net', 'uniforms:gold', 'helmets:gold:extra', '__proto__']) {
    assert.deepEqual(itemState(save, id), { kind: 'unknown' });
    assert.deepEqual(buy(save, id), { kind: 'unknown' });
    assert.deepEqual(wear(save, id), { kind: 'unknown' });
  }
  assert.equal(buy(save, 'guns:sand').kind, 'no-coins');
  assert.equal(buy(save, 'uniforms:patch').kind, 'need-stars');
  const empty = {} as Save;
  assert.notEqual(buy(empty, 'helmets:net').kind, 'ok');
  assert.notEqual(wear(empty, 'guns:steel').kind, 'ok');
  assert.notEqual(buy({ ...empty, coins: 500 }, 'helmets:net').kind, 'ok');
  assert.equal(totalStars(empty), 0);
  save.stars = { 1: 10, 2: Infinity, 3: NaN, 42: 3 };
  assert.equal(buy(save, 'uniforms:patch').kind, 'need-stars');
  save.stars = { 1: 3, 2: 3, 3: 3, 4: 1 };
  const earned = buy(save, 'uniforms:patch');
  assert.equal(earned.kind, 'ok');
  assert.equal(earned.save.coins, 0);
});

test('shop: buying changes only coins and owned', () => {
  const save = newSave();
  save.coins = 1000;
  save.stars[1] = 3;
  save.totals.kills = 19;
  save.seen.push('bunker');
  const before = structuredClone(save);
  const purchase = buy(save, 'helmets:goggles');
  assert.equal(purchase.kind, 'ok');
  const after = { ...before, coins: 100, owned: { ...before.owned, helmets: ['standard', 'goggles'] } };
  assert.deepEqual(purchase.save, after);
  const equipped = wear(purchase.save, 'helmets:goggles');
  assert.equal(equipped.kind, 'ok');
  assert.deepEqual(equipped.save, { ...after, wearing: { ...before.wearing, helmet: 'goggles' } });
  assert.deepEqual(purchase.save, after);
  assert.deepEqual(save, before);

  for (const row of [...Object.values(shop).flat(), ...ITEMS]) {
    assert.ok(!('strength' in row) && !('speed' in row), row.id);
  }
});
