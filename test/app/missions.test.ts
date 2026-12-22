import { tap } from '../../src/app/router.ts';
import { createCanvas } from '@napi-rs/canvas';
import type { Ctx } from '../../src/render/primitives.ts';
import { createMissionsController, drawTile, shakeOffset, starTotal, tapAction, tileAt } from '../../src/app/missions.ts';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { isOpen, missionBlocks, starRow, tileBox, tileView } from '../../src/app/missions.ts';
import { newSave } from '../../src/app/save.ts';
import { SCREENS, type Box } from '../../src/app/screens.ts';
import { ENDLESS } from '../../src/core/data/missions.ts';

test('missions: two blocks of ten', () => {
  const [first, second] = missionBlocks();
  assert.deepEqual(first, Array.from({ length: 10 }, (_, index) => index + 1));
  assert.deepEqual(second, Array.from({ length: 10 }, (_, index) => index + 11));
  assert.ok(![...first, ...second].includes(ENDLESS.id));
  assert.ok(Object.isFrozen(first) && Object.isFrozen(second));
});

test('missions: tile boxes stay inside their list', () => {
  const screen = SCREENS.find(({ id }) => id === 'missions');
  assert.ok(screen);
  const lists = screen.elements.filter(({ kind }) => kind === 'list');
  assert.equal(lists.length, 2);
  const placed: Box[] = [];
  for (const [part, ids] of missionBlocks().entries()) {
    const list = lists[part];
    assert.ok(list);
    for (const [index, id] of ids.entries()) {
      const tile = tileBox(id);
      assert.deepEqual(tile, {
        x: list.x + (index % 2) * 330, y: list.y + Math.floor(index / 2) * 102, w: 310, h: 90,
      });
      assert.ok(tile.x >= list.x && tile.x + tile.w <= list.x + list.w);
      assert.ok(tile.y >= list.y && tile.y + tile.h <= list.y + list.h);
      for (const other of placed) {
        assert.ok(tile.x >= other.x + other.w || tile.x + tile.w <= other.x
          || tile.y >= other.y + other.h || tile.y + tile.h <= other.y);
      }
      placed.push(tile);
    }
  }
  assert.equal(placed.length, 20);
  assert.throws(() => tileBox(ENDLESS.id), RangeError);
});

test('missions: unlock rule previous mission won', () => {
  const { stars } = newSave();
  assert.equal(isOpen(stars, 1), true);
  assert.equal(isOpen(stars, 2), false);
  assert.equal(isOpen({ 1: 0 }, 2), false);
  assert.equal(isOpen({ 1: 1 }, 2), true);
  assert.equal(isOpen({ 1: 3, 3: 1 }, 3), false);
  assert.equal(isOpen({ 1: 3, 3: 1 }, 4), true);
  assert.equal(isOpen({ 10: 1, 18: 3 }, 20), false);
  assert.equal(isOpen({ 10: 1, 19: 1 }, 20), true);
  assert.equal(isOpen({ 10: 1 }, ENDLESS.id), false);
});

test('missions: part 2 locked until mission 10', () => {
  const [, second] = missionBlocks();
  assert.deepEqual(second.filter(id => isOpen({ 12: 1, 19: 1 }, id)), []);
  assert.deepEqual(second.filter(id => isOpen({ 10: 0, 12: 3 }, id)), []);
  assert.deepEqual(second.filter(id => isOpen({ 10: 1 }, id)), [11]);
  assert.equal(isOpen({ 10: 1, 12: 1 }, 13), true);
});

test('missions: star row shows filled and empty', () => {
  assert.deepEqual([0, 1, 2, 3, 7].map(starRow), ['☆☆☆', '★☆☆', '★★☆', '★★★', '★★★']);
  assert.equal(starRow(-1), '☆☆☆');
  assert.equal(starRow(1.8), '★☆☆');
  assert.equal(starRow(NaN), '☆☆☆');
  assert.equal(starRow(Infinity), '★★★');
});

test('missions: tile view shows stars or lock', () => {
  const save = newSave();
  assert.deepEqual(tileView(save, 1), { kind: 'open', id: 1, nameKey: 'm1.name', stars: '☆☆☆', box: tileBox(1) });
  assert.deepEqual(tileView({ ...save, stars: { 1: 1, 2: 2 } }, 2), {
    kind: 'open', id: 2, nameKey: 'm2.name', stars: '★★☆', box: tileBox(2),
  });
  assert.deepEqual(tileView({ ...save, stars: { 12: 1, 13: 3 } }, 13), {
    kind: 'locked', id: 13, nameKey: 'm13.name', box: tileBox(13),
  });
});

function recording() {
  const lines: string[] = [];
  const c = createCanvas(720, 1280).getContext('2d') as unknown as Ctx;
  c.fillText = label => { lines.push(label); };
  return { c, lines };
}

test('missions: open tile writes', () => {
  const { c, lines } = recording();
  drawTile(c, tileView({ ...newSave(), stars: { 1: 2 } }, 1), key => 'translated ' + key);
  assert.deepEqual(lines, ['01', 'translated m1.name', '★★☆']);
});

test('missions: locked tile writes', () => {
  const { c, lines } = recording();
  drawTile(c, tileView(newSave(), 2), key => key);
  assert.deepEqual(lines, ['02', 'm2.name', 'menu.locked']);
});

test('missions: controller draws twenty', () => {
  let reads = 0;
  const board = createMissionsController(() => { reads++; return newSave(); }, k => k);
  board.enter();
  const { c, lines } = recording();
  board.draw(c, 100);
  assert.deepEqual(lines.filter(line => /^m\d+\.name$/.test(line)),
    Array.from({ length: 20 }, (_, i) => 'm' + (i + 1) + '.name'));
  board.draw(c, 200);
  assert.equal(reads, 1);
  assert.equal(board.views.filter(tile => tile.kind === 'open').length, 1);
  assert.deepEqual(board.action('menu.back'), { kind: 'pop' });
});

test('missions: everything fits without scroll', () => {
  const screen = SCREENS.find(({ id }) => id === 'missions')!;
  const tiles = missionBlocks().flat().map(tileBox);
  for (const { x, y, w, h } of [...screen.elements, ...tiles]) {
    assert.ok(x >= 0 && y >= 0 && x + w <= 720 && y + h <= 1280);
  }
  for (const tile of tiles) {
    for (const area of screen.elements.filter(e => e.kind !== 'list')) {
      assert.ok(tile.x >= area.x + area.w || tile.x + tile.w <= area.x ||
        tile.y >= area.y + area.h || tile.y + tile.h <= area.y);
    }
  }
});

test('missions: tap finds the tile', () => {
  const save = newSave();
  const tiles = missionBlocks().flat().map(id => tileView(save, id));
  assert.equal(tileAt(tiles, 40, 110)?.id, 1);
  assert.equal(tileAt(tiles, 680, 1188)?.id, 20);
  assert.equal(tileAt(tiles, 360, 135), null);
  assert.equal(tileAt(tiles, 120, 207), null);
  assert.equal(tileAt(tiles, 84, 1252), null);
});

test('missions: open tap opens brief, locked tap does not', () => {
  const board = createMissionsController(() => newSave(), key => key);
  board.enter();
  const route = { stack: ['missions'], controllers: { missions: board, brief: board } } as const;
  assert.deepEqual(tapAction(board.views, 100, 120), { kind: 'brief', id: 1 });
  assert.deepEqual(tapAction(board.views, 400, 120), { kind: 'locked', id: 2 });
  assert.equal(tapAction(board.views, 356, 120), null);
  assert.deepEqual(tap(route, 400, 120, 600).stack, ['missions']);
  assert.deepEqual(tap(route, 100, 120, 650).stack, ['missions', 'brief']);
});

test('missions: locked tap asks for the locked sound', () => {
  const heard: string[] = [];
  const board = createMissionsController(newSave, k => k, undefined, name => heard.push(name));
  board.enter();
  assert.deepEqual(board.action('list', 410, 121), { kind: 'stay' });
  assert.deepEqual(heard, ['locked']);
  assert.equal(board.chosen, null);
  board.action('list', 355, 120);
  board.action('list', 101, 121);
  assert.deepEqual(heard, ['locked', 'tap']);
  assert.equal(board.chosen, 1);
});

test('missions: shake settles to zero', () => {
  for (const ms of [-100, 0, 300, 301, 1000]) assert.equal(shakeOffset(ms), 0);
  assert.ok(shakeOffset(25) > 7 && shakeOffset(25) < 8);
  assert.ok(shakeOffset(75) < 0);
  assert.ok(Math.abs(shakeOffset(275)) < 1);
});

test('missions: star total ignores endless', () => {
  assert.deepEqual(starTotal({}), { earned: 0, max: 60 });
  const full = Object.fromEntries(missionBlocks().flat().map(id => [id, 3]));
  assert.deepEqual(starTotal(full), { earned: 60, max: 60 });
  assert.deepEqual(starTotal({ 1: 8, 2: -1, 3: 2, 21: 3 }), { earned: 5, max: 60 });
});

test('missions: a played save shows stars and locks', () => {
  const board = createMissionsController(() => ({ stars: { 1: 3, 2: 1, 3: 2 } }), k => k);
  board.enter();
  const { c, lines } = recording();
  board.draw(c, 1);
  assert.ok(lines.includes('6 / 60'));
  assert.deepEqual(lines.filter(s => /^[★☆]{3}$/.test(s)), ['★★★', '★☆☆', '★★☆', '☆☆☆']);
  assert.equal(board.views[3]?.kind, 'open');
  assert.equal(board.views[4]?.kind, 'locked');
});

test('missions: entering again rebuilds the tiles', () => {
  let save = newSave();
  const board = createMissionsController(() => save, k => k);
  board.enter();
  board.action('list', 404, 121, 500);
  assert.equal(board.moving, true);
  const old = board.views;
  save = { ...save, stars: { 1: 2 } };
  board.enter();
  assert.equal(board.moving, false);
  assert.equal(old[1]?.kind, 'locked');
  assert.equal(board.views[1]?.kind, 'open');
  assert.deepEqual(board.views[0], tileView(save, 1));
});
