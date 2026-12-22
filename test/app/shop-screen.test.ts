import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { drawShopScreen, selectShopAt, shopHit, shopScreenNew } from '../../src/app/shop-screen.ts';
import { tr } from '../../src/core/data/strings.ts';
import { fakeCanvas } from './fake-canvas.ts';

test('shop screen: a tab tap changes the tab', () => {
  const state = shopScreenNew();
  assert.deepEqual(state, { tab: 'uniforms', selected: null });
  assert.deepEqual(shopHit(state, 350, 450), { kind: 'tab', tab: 'guns' });
  const next = selectShopAt(state, 350, 450);
  assert.deepEqual(next, { tab: 'guns', selected: null });
  assert.equal(state.tab, 'uniforms');
  assert.deepEqual(shopHit(next, 610, 450), { kind: 'tab', tab: 'helmets' });
  assert.deepEqual(shopHit(next, 90, 1231), { kind: 'back' });
  assert.equal(selectShopAt(next, 400, 404), next);

  const save = newSave();
  save.coins = 1250;
  save.stars = { 1: 2, 2: 1 };
  const { c } = fakeCanvas();
  const painted: string[] = [];
  c.fillText = label => { painted.push(label); };
  drawShopScreen(c, next, save, tr(2));
  for (const label of ['Coins 1,250', 'Stars 3', 'Uniforms', 'Gun colours', 'Helmets']) {
    assert.ok(painted.includes(label), label);
  }
});
