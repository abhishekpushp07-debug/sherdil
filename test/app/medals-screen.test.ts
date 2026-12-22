import assert from 'node:assert/strict';
import { test } from 'node:test';
import medals from '../../design/medals.json' with { type: 'json' };
import { STRINGS, tr } from '../../src/core/data/strings.ts';
import { newSave } from '../../src/app/save.ts';
import { drawMedalDetail, medalAt, medalTap, drawMedalsScreen, medalCellBox, medalFamily, MEDALS_LIST_BOX, MEDALS_SCROLL_MAX, medalsBackHit,
  medalsPointer, medalsScrollNew, scrollMedals } from '../../src/app/medals-screen.ts';
import { drawMedalIcon } from '../../src/render/medal-icon.ts';
import { fakeCanvas } from './fake-canvas.ts';

test('medals screen: all medal words are localized', () => {
  assert.equal(Object.keys(STRINGS).filter(key => key.startsWith('medal.name.')).length, 46);
  assert.equal(Object.keys(STRINGS).filter(key => key.startsWith('medal.how.')).length, 46);
  for (const { id, name } of medals) {
    assert.equal(STRINGS[`medal.name.${id}`]?.[0], name, id);
    for (const part of ['name', 'how']) {
      const row = STRINGS[`medal.${part}.${id}`];
      assert.ok(row, id);
      assert.ok(row.every(value => value.trim().length > 0), id);
      assert.match(row[1], /\p{Script=Devanagari}/u, id);
    }
  }
});

test('medals screen: two columns scroll to the last badge', () => {
  const list = MEDALS_LIST_BOX;
  const left = medalCellBox(0), right = medalCellBox(1), last = medalCellBox(45, MEDALS_SCROLL_MAX);
  assert.deepEqual(left, { x: 40, y: 110, w: 310, h: 120 });
  assert.deepEqual(right, { ...left, x: 370 });
  assert.equal(last.y + last.h, list.y + list.h);
  const initial = medalsScrollNew();
  assert.equal(medalsPointer(initial, { kind: 'down', x: 3, y: 3, id: 1 }), initial);
  const held = medalsPointer(initial, { kind: 'down', x: 70, y: 500, id: 1 });
  assert.equal(medalsPointer(held, { kind: 'move', x: 70, y: 200, id: 2 }), held);
  const moved = medalsPointer(held, { kind: 'move', x: 70, y: 200, id: 1 });
  assert.equal(moved.offset, 300);
  const released = medalsPointer(moved, { kind: 'up', x: 70, y: 100, id: 1 });
  assert.deepEqual(released, { offset: 400, drag: null });
  assert.equal(scrollMedals(released, -10_000).offset, 0);
  const bottom = scrollMedals(released, 10_000);
  assert.equal(bottom.offset, MEDALS_SCROLL_MAX);
  assert.ok(medalsBackHit(90, 1228));

  const profile = newSave();
  profile.medals.pehli_jeet = '2026-08-15';
  const { c, marks } = fakeCanvas();
  const words: string[] = [];
  c.fillText = label => { words.push(label); };
  drawMedalsScreen(c, profile, tr(2), { progress: id => id === 'taare_15' ? { have: 4, need: 15 } : null });
  assert.ok(words.includes('First Win'));
  assert.ok(words.some(label => label.includes('2026')));
  assert.ok(words.includes('4 / 15'));
  assert.ok(marks.some(mark => mark.colour === '#9cb8bf' && mark.path.some(shape =>
    shape.kind === 'box' && Math.abs(shape.w - 97 * 4 / 15) < 1e-8)));
  assert.ok(!words.includes('Tribute'));
  words.length = 0;
  drawMedalsScreen(c, profile, tr(2), { scroll: bottom.offset });
  assert.ok(words.includes('Tribute'));
  assert.ok(!words.includes('First Win'));
});

test('medals screen: seven drawn badge shapes fit their cells', () => {
  const ids = ['taare_15', 'dher_100', 'bina_kharonch', 'insas_8', 'poori_toli', 'endless_5', 'roz_7'] as const;
  assert.deepEqual(ids.map(medalFamily), ['star', 'target', 'shield', 'weapon', 'squad', 'clock', 'calendar']);
  const { c, marks } = fakeCanvas();
  const pictures = new Set<string>();
  for (const id of ids) {
    marks.length = 0;
    drawMedalIcon(c, 76, 165, medalFamily(id), true);
    pictures.add(JSON.stringify(marks.map(mark => mark.path)));
    assert.ok(marks.some(mark => mark.colour === '#f8d79a'));
    assert.ok(c.getTransform().isIdentity);
    marks.length = 0;
    drawMedalIcon(c, 76, 165, medalFamily(id), false);
    assert.ok(marks.some(mark => mark.colour === '#bacbd0'));
  }
  assert.equal(pictures.size, 7);
});

test('medals inspect: taps follow scrolled cards but a swipe cannot open one', () => {
  assert.equal(medalAt(380, 1170, MEDALS_SCROLL_MAX), 'shraddhanjali');
  assert.equal(medalAt(360, 1170, MEDALS_SCROLL_MAX), null);
  assert.equal(medalAt(220, 234, 0), null);
  assert.equal(medalAt(200, 1199, MEDALS_SCROLL_MAX), null);
  const up = { id: 3, kind: 'up' as const, x: 115, y: 180 };
  const start = medalsPointer(medalsScrollNew(), { ...up, kind: 'down' });
  assert.equal(medalTap(start, up), 'pehli_jeet');
  assert.equal(medalTap(start, { ...up, kind: 'cancel' }), null);
  assert.equal(medalTap(start, { ...up, id: 2 }), null);
  assert.equal(medalTap(start, { ...up, x: 160 }), null);
  const moved = medalsPointer(start, { ...up, kind: 'move', y: 138 });
  const returned = medalsPointer(moved, { ...up, kind: 'move' });
  assert.equal(medalTap(returned, up), null);
});

test('medals detail: show the goal and coin amount without claiming again', () => {
  const save = newSave();
  save.medals.shraddhanjali = '2026-12-22';
  const { c } = fakeCanvas();
  const labels: string[] = [];
  c.fillText = value => labels.push(value);
  const before = JSON.stringify(save);
  drawMedalDetail(c, 'shraddhanjali', save, tr(2), null);
  assert.match(labels.join(' '), /Read the tribute to the end\. Earned.*22 Dec 2026.*50 Coins OK/);
  for (const lang of [0, 1, 2] as const) {
    for (const item of medals) {
      labels.length = 0;
      drawMedalDetail(c, item.id as Parameters<typeof drawMedalDetail>[1], save, tr(lang), null);
      assert.ok(labels.join(' ').includes(item.coins + ' ' + tr(lang)('reward.coins')));
      assert.ok(c.getTransform().isIdentity);
    }
  }
  drawMedalDetail(c, 'taare_15', save, tr(2), { have: 4, need: 15 });
  assert.ok(labels.includes('4 / 15'));
  assert.equal(JSON.stringify(save), before);
});
