import assert from 'node:assert/strict';
import { test } from 'node:test';
import screenData from '../../design/screens.json' with { type: 'json' };
import { cardBoxes, cardHit, chooseCard, tickCards, type CardSelection } from '../../src/app/card-selection.ts';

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

test('cards: pick is sent after 120 ms', () => {
  const idle: CardSelection = { kind: 'idle' };
  assert.equal(chooseCard(idle, null), idle);
  assert.deepEqual(tickCards(idle, 500), { state: idle, scale: 1, pick: null });

  const chosen = chooseCard(idle, 0);
  assert.deepEqual(chosen, { kind: 'chosen', index: 0, elapsed: 0 });
  const midway = tickCards(chosen, 60);
  assert.equal(midway.pick, null);
  assert.ok(midway.scale > 1 && midway.scale < 1.05);
  assert.equal(chooseCard(midway.state, 2), midway.state);
  assert.deepEqual(tickCards(midway.state, -1), midway);
  assert.deepEqual(tickCards(midway.state, NaN), midway);

  const beforeEnd = tickCards(midway.state, 59);
  assert.equal(beforeEnd.pick, null);
  assert.ok(beforeEnd.scale > midway.scale);
  const done = tickCards(beforeEnd.state, 1);
  assert.deepEqual(done, { state: idle, scale: 1, pick: 0 });
  assert.equal(tickCards(done.state, 120).pick, null);
  assert.deepEqual(tickCards(chooseCard(done.state, 2), 500), { state: idle, scale: 1, pick: 2 });
});
