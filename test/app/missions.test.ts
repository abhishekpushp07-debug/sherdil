import assert from 'node:assert/strict';
import { test } from 'node:test';
import { missionBlocks, tileBox } from '../../src/app/missions.ts';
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
