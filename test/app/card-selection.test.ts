import assert from 'node:assert/strict';
import { test } from 'node:test';
import screenData from '../../design/screens.json' with { type: 'json' };
import { cardBoxes, cardHit } from '../../src/app/card-selection.ts';

test('cards: boxes match the design list', () => {
  const screen = screenData.find(screen => screen.id === 'cards');
  assert.ok(screen);
  const panels = screen.elements.filter(element => element.kind === 'panel');
  assert.equal(panels.length, 3);
  assert.deepEqual(cardBoxes(), panels.map(({ x, y, w, h }) => ({ x, y, w, h })));
});

test('cards: no way out without choosing', () => {
  assert.equal(cardHit(360, 495), 0);
  assert.equal(cardHit(360, 715), 1);
  assert.equal(cardHit(360, 935), 2);
  assert.equal(cardHit(60, 400), 0);
  assert.equal(cardHit(660, 1030), 2);

  const outside = [[360, 605], [360, 825], [690, 56], [360, 300],
    [59, 495], [661, 495], [0, 0], [720, 0], [0, 1280], [720, 1280]] as const;
  for (const [x, y] of outside) assert.equal(cardHit(x, y), null, `outside at ${x}, ${y}`);
});
