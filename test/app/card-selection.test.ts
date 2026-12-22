import assert from 'node:assert/strict';
import { test } from 'node:test';
import screenData from '../../design/screens.json' with { type: 'json' };
import { cardBoxes } from '../../src/app/card-selection.ts';

test('cards: boxes match the design list', () => {
  const screen = screenData.find(screen => screen.id === 'cards');
  assert.ok(screen);
  const panels = screen.elements.filter(element => element.kind === 'panel');
  assert.equal(panels.length, 3);
  assert.deepEqual(cardBoxes(), panels.map(({ x, y, w, h }) => ({ x, y, w, h })));
});
