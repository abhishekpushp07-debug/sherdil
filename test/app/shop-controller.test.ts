import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { dispatch, type RouterState } from '../../src/app/router.ts';
import { newSave, type Save } from '../../src/app/save.ts';
import { createShopController } from '../../src/app/shop-controller.ts';
import { gridBoxes, SHOP_PREVIEW_BOX } from '../../src/app/shop-screen.ts';
import { ITEMS, type Tab } from '../../src/app/shop.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { lookFor, type Look } from '../../src/render/look.ts';
import type { Ctx } from '../../src/render/primitives.ts';

function fixture(initial = newSave()) {
  let save = initial;
  const writes: Save[] = [];
  const sounds: string[] = [];
  const previews: { look: Look; tab: Tab; at: number }[] = [];
  let invalidations = 0, dismissed = 0;
  const labels: string[] = [];
  const c = createCanvas(720, 1280).getContext('2d') as unknown as Ctx;
  c.fillText = label => { labels.push(label); };
  const controller = createShopController({
    getSave: () => save,
    write(next) { writes.push(next); save = next; return { kind: 'ok' }; },
    routeSound: sound => { sounds.push(sound); },
    invalidate() { invalidations++; },
    dismiss() { dismissed++; },
    t: key => STRINGS[key]?.[2] ?? key,
    preview(_context, bounds, look, tab, at) {
      assert.deepEqual(bounds, SHOP_PREVIEW_BOX);
      previews.push({ look, tab, at });
    },
  });
  return {
    controller, writes, sounds, previews,
    get save() { return save; },
    get invalidations() { return invalidations; },
    get dismissed() { return dismissed; },
    draw(at = 0) {
      labels.length = 0;
      controller.draw?.(c, at);
      return [...labels];
    },
  };
}

function tile(tab: Tab, id: string): [number, number] {
  const box = gridBoxes(ITEMS.filter(item => item.tab === tab)).find(box => box.id === id);
  assert.ok(box, id);
  return [box.x + box.w / 2, box.y + box.h / 2];
}

test('shop controller: opens and previews selections', () => {
  const shop = fixture();
  const before = structuredClone(shop.save);
  const home = { enter() {}, leave() {}, action: () => ({ kind: 'push', id: 'shop' } as const) };
  const state: RouterState = { stack: ['home'], controllers: { home, shop: shop.controller } };
  let route = dispatch(state, 'menu.shop');
  assert.deepEqual(route.stack, ['home', 'shop']);
  assert.ok(shop.draw(50).includes('Shop'));
  assert.deepEqual(shop.previews.at(-1), { look: lookFor(before.wearing), tab: 'uniforms', at: 50 });

  route = dispatch(route, 'shop.touch', ...tile('uniforms', 'uniforms:snow'), 100);
  shop.draw(100);
  assert.deepEqual(shop.previews.at(-1), { look: lookFor({ ...before.wearing, uniform: 'snow' }), tab: 'uniforms', at: 100 });
  route = dispatch(route, 'shop.touch', 360, 455, 110);
  shop.draw(110);
  assert.deepEqual(shop.previews.at(-1), { look: lookFor(before.wearing), tab: 'guns', at: 110 });
  assert.deepEqual(shop.save, before);
  assert.equal(shop.writes.length, 0);
  assert.ok(shop.invalidations > 0);
  assert.deepEqual(dispatch(route, 'menu.back').stack, ['home']);
  assert.equal(shop.dismissed, 1);
});
