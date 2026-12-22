import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { shopAsk, shopCancel, shopConfirmItem, shopFlowNew } from '../../src/app/shop-flow.ts';
import { ITEMS } from '../../src/app/shop.ts';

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
