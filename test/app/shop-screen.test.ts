import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { drawShopScreen, gridBoxes, previewWearing, selectShopAt, SHOP_PREVIEW_BOX, shopHit, shopScreenNew } from '../../src/app/shop-screen.ts';
import { ITEMS } from '../../src/app/shop.ts';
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

test('shop screen: grid has three columns', () => {
  const uniforms = ITEMS.filter(item => item.tab === 'uniforms');
  const boxes = gridBoxes(uniforms);
  assert.equal(boxes.length, 12);
  assert.deepEqual(boxes.map(box => box.id), uniforms.map(item => item.id));
  assert.deepEqual([...new Set(boxes.map(box => box.x))], [40, 260, 480]);
  assert.equal(new Set(boxes.map(box => box.y)).size, 4);
  for (const [index, box] of boxes.entries()) {
    assert.equal(box.w, 200);
    assert.equal(box.h, 150);
    assert.ok(box.x >= 40 && box.x + box.w <= 680);
    assert.ok(box.y >= 510 && box.y + box.h <= 1130);
    for (const earlier of boxes.slice(0, index)) {
      assert.ok(box.x >= earlier.x + earlier.w || earlier.x >= box.x + box.w
        || box.y >= earlier.y + earlier.h || earlier.y >= box.y + box.h);
    }
  }
});

test('shop screen: a tile tap selects the item', () => {
  const state = shopScreenNew();
  assert.deepEqual(shopHit(state, 330, 560), { kind: 'item', id: 'uniforms:snow' });
  const chosen = selectShopAt(state, 330, 560);
  assert.deepEqual(chosen, { tab: 'uniforms', selected: 'uniforms:snow' });
  assert.equal(selectShopAt(chosen, 330, 560), chosen);
  assert.deepEqual(shopHit(chosen, 540, 1210), { kind: 'action' });
  assert.equal(shopHit(state, 540, 1210), null);
  assert.deepEqual(selectShopAt(chosen, 330, 453), { tab: 'guns', selected: null });

  const { c, marks } = fakeCanvas();
  const labels: string[] = [];
  c.fillText = label => { labels.push(label); };
  const save = newSave();
  drawShopScreen(c, chosen, save, tr(2));
  for (const label of ['Barfila Safed', '500 Coins', 'Worn', '10 Stars needed']) assert.ok(labels.includes(label), label);
  assert.ok(marks.some(mark => mark.mode === 'fill' && mark.colour === '#e6bd83'
    && mark.path.some(shape => shape.kind === 'box' && shape.x === 260 && shape.y === 510 && shape.w === 200)));
});

test('shop screen: preview uses the selected item', () => {
  const save = newSave();
  const worn = { ...save.wearing };
  assert.deepEqual(previewWearing(save.wearing, 'uniforms:snow'), { ...worn, uniform: 'snow' });
  assert.deepEqual(previewWearing(save.wearing, 'guns:snow'), { ...worn, gun: 'snow' });
  assert.deepEqual(previewWearing(save.wearing, 'helmets:gold'), { ...worn, helmet: 'gold' });
  assert.deepEqual(previewWearing(save.wearing, 'helmets:snow'), worn);
  assert.notEqual(previewWearing(save.wearing, null), save.wearing);

  const state = selectShopAt(shopScreenNew(), 330, 560);
  const { c, marks } = fakeCanvas();
  drawShopScreen(c, state, save, tr(2));
  assert.ok(marks.some(mark => mark.mode === 'fill' && mark.colour === '#dde3e8'
    && Math.abs(Math.hypot(mark.transform.a, mark.transform.b) - 6) < 1e-8));
  let custom = 0;
  drawShopScreen(c, state, save, tr(2), { preview: (_context, bounds, look) => {
    assert.deepEqual(bounds, SHOP_PREVIEW_BOX);
    assert.equal(look.body, '#DDE3E8');
    custom++;
  } });
  assert.equal(custom, 1);
  assert.deepEqual(save.wearing, worn);
});
