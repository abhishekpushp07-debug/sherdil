import assert from 'node:assert/strict';
import { test } from 'node:test';
import medals from '../../design/medals.json' with { type: 'json' };
import { STRINGS, tr } from '../../src/core/data/strings.ts';
import { newSave } from '../../src/app/save.ts';
import { drawMedalsScreen, medalCellBox, MEDALS_LIST_BOX, MEDALS_SCROLL_MAX, medalsBackHit,
  medalsPointer, medalsScrollNew, scrollMedals } from '../../src/app/medals-screen.ts';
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
