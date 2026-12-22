import assert from 'node:assert/strict';
import { test } from 'node:test';
import { loadSave, newSave, writeSave, type Save } from '../../src/app/save.ts';
import { shopAsk, shopButtonLabel, shopCancel, shopConfirm, shopConfirmItem, shopFlowNew, shopNotice, shopPress } from '../../src/app/shop-flow.ts';
import { buy, ITEMS } from '../../src/app/shop.ts';
import { memoryStorage } from '../../src/platform/storage.ts';

test('shop screen: cancel keeps the coins', () => {
  const save = { ...newSave(), coins: 1000 };
  const before = structuredClone(save);
  const flow = shopFlowNew();
  assert.equal(shopConfirmItem(flow), null);
  const opened = shopAsk(flow, save, 'uniforms:snow');
  assert.equal(opened.confirmId, 'uniforms:snow');
  assert.equal(shopConfirmItem(opened), ITEMS.find(item => item.id === 'uniforms:snow'));
  assert.equal(shopAsk(opened, save, 'uniforms:desert'), opened);
  assert.deepEqual(shopCancel(opened), flow);
  assert.equal(shopCancel(flow), flow);
  assert.deepEqual(save, before);

  assert.equal(shopAsk(flow, { ...save, coins: 499 }, 'uniforms:snow'), flow);
  assert.equal(shopAsk(flow, save, 'uniforms:patch'), flow);
});

test('shop screen: confirm writes the save', () => {
  const now = '2026-12-22T00:00:00.000Z';
  const storage = memoryStorage();
  const save = { ...newSave(now), coins: 1000, stars: { 1: 3, 2: 3, 3: 3, 4: 1 } };
  const before = structuredClone(save);
  let writes = 0;
  const write = (next: Save) => { writes++; return writeSave(storage, next, now); };
  const asked = shopPress(shopFlowNew(), save, 'uniforms:snow', write);
  assert.equal(asked.kind, 'confirm');
  assert.equal(asked.save, save);
  assert.equal(shopPress(asked.flow, save, 'uniforms:patch', write).kind, 'stay');
  assert.equal(writes, 0);

  const failed = shopConfirm(asked.flow, save, () => ({ kind: 'failed' }));
  assert.equal(failed.kind, 'write-failed');
  assert.equal(failed.save, save);

  const bought = shopConfirm(asked.flow, save, write);
  assert.equal(bought.kind, 'bought');
  assert.equal(bought.flow.confirmId, null);
  assert.equal(bought.save.coins, 500);
  assert.equal(writes, 1);
  assert.deepEqual(loadSave(storage, now), { kind: 'ok', save: bought.save });
  assert.equal(shopConfirm(bought.flow, bought.save, write).kind, 'stay');
  assert.equal(shopConfirm(asked.flow, bought.save, write).kind, 'stay');
  assert.equal(writes, 1);

  const taken = shopPress(bought.flow, bought.save, 'uniforms:patch', write);
  assert.equal(taken.kind, 'bought');
  assert.equal(taken.flow.confirmId, null);
  assert.equal(taken.save.coins, 500);
  assert.deepEqual(taken.save.stars, before.stars);
  assert.deepEqual(taken.save.owned.uniforms, ['jungle', 'snow', 'patch']);
  assert.equal(writes, 2);
  assert.deepEqual(loadSave(storage, now), { kind: 'ok', save: taken.save });
  assert.deepEqual(save, before);
});

test('shop screen: button label follows the state', () => {
  const save = { ...newSave(), coins: 500, stars: { 1: 3, 2: 3, 3: 3, 4: 1 } };
  assert.equal(shopButtonLabel(save, null), null);
  assert.equal(shopButtonLabel(save, 'uniforms:missing'), null);
  assert.equal(shopButtonLabel(save, 'uniforms:jungle'), 'shop.worn');
  assert.equal(shopButtonLabel(save, 'uniforms:snow'), 'shop.buy');
  assert.equal(shopButtonLabel(save, 'uniforms:patch'), 'shop.take');
  assert.equal(shopButtonLabel(save, 'uniforms:black'), 'shop.buy');
  assert.equal(shopButtonLabel(save, 'helmets:gold'), 'shop.take');

  const bought = buy(save, 'uniforms:snow');
  assert.equal(bought.kind, 'ok');
  if (bought.kind !== 'ok') assert.fail('Missing snow uniform');
  assert.equal(shopButtonLabel(bought.save, 'uniforms:snow'), 'shop.wear');
  const writes: Save[] = [];
  const write = (next: Save) => { writes.push(next); return { kind: 'ok' } as const; };
  const changed = shopPress(shopFlowNew(), bought.save, 'uniforms:snow', write);
  assert.equal(changed.kind, 'worn');
  assert.equal(changed.save.wearing.uniform, 'snow');
  assert.equal(bought.save.wearing.uniform, 'jungle');
  assert.equal(changed.save.coins, bought.save.coins);
  assert.deepEqual(writes, [changed.save]);
  assert.equal(shopButtonLabel(changed.save, 'uniforms:snow'), 'shop.worn');
  const repeated = shopPress(changed.flow, changed.save, 'uniforms:snow', write);
  assert.equal(repeated.kind, 'stay');
  assert.equal(repeated.save, changed.save);
  assert.equal(writes.length, 1);
});

test('shop screen: buy plays buy once', () => {
  const save = { ...newSave(), coins: 500, stars: { 1: 3, 2: 3, 3: 3, 4: 1 } };
  let writes = 0;
  const write = () => { writes++; return { kind: 'ok' } as const; };
  const opened = shopPress(shopFlowNew(), save, 'uniforms:snow', write);
  assert.equal(opened.sound, 'tap');
  const failed = shopConfirm(opened.flow, save, () => ({ kind: 'failed' }));
  assert.equal(failed.sound, undefined);

  const bought = shopConfirm(opened.flow, save, write);
  assert.equal(bought.sound, 'buy');
  const duplicate = shopConfirm(opened.flow, bought.save, write);
  assert.equal(duplicate.sound, undefined);
  const taken = shopPress(bought.flow, bought.save, 'uniforms:patch', write);
  assert.equal(taken.sound, 'buy');
  const worn = shopPress(taken.flow, taken.save, 'uniforms:patch', write);
  assert.equal(worn.sound, 'tap');
  assert.equal(writes, 3);
});

test('shop screen: locked item plays locked', () => {
  const save = { ...newSave(), coins: 499 };
  const before = structuredClone(save);
  const write = () => assert.fail('A refused action must not write a save');
  for (const [id, key] of [['uniforms:snow', 'shop.noCoins'], ['uniforms:patch', 'shop.needStars']] as const) {
    const result = shopPress(shopFlowNew(), save, id, write, 1200);
    assert.equal(result.kind, 'locked');
    assert.equal(result.sound, 'locked');
    assert.equal(result.save, save);
    assert.equal(result.flow.confirmId, null);
    assert.equal(shopNotice(result.flow, 1200), key);
    assert.equal(shopNotice(result.flow, 3199), key);
    assert.equal(shopNotice(result.flow, 3200), null);
  }

  const ready = shopPress(shopFlowNew(), { ...save, coins: 500 }, 'uniforms:snow', write, 2000);
  assert.equal(ready.kind, 'confirm');
  const stale = shopConfirm(ready.flow, save, write, 2500);
  assert.equal(stale.kind, 'locked');
  assert.equal(stale.sound, 'locked');
  assert.equal(stale.save, save);
  assert.equal(stale.flow.confirmId, null);
  assert.equal(shopNotice(stale.flow, 4499), 'shop.noCoins');
  assert.equal(shopNotice(stale.flow, 4500), null);
  assert.deepEqual(save, before);
});
