import assert from 'node:assert/strict';
import { test } from 'node:test';
import { buttonsFor, resultButtonId, resultScreen, resultTap } from '../../src/app/result-buttons.ts';
import { SCREENS } from '../../src/app/screens.ts';

test('results: won buttons change with the mission', () => {
  assert.deepEqual(buttonsFor({ kind: 'won', mission: 19 }, true), ['again', 'next', 'home', 'double']);
  assert.deepEqual(buttonsFor({ kind: 'won', mission: 19 }, false), ['again', 'next', 'home']);
  assert.deepEqual(buttonsFor({ kind: 'won', mission: 20 }, true), ['again', 'home', 'double']);
  assert.deepEqual(buttonsFor({ kind: 'won', mission: 21 }, true), ['again', 'home', 'double']);
});

test('results: every win button id exists', () => {
  const win = SCREENS.find(screen => screen.id === 'win');
  assert.ok(win);
  const contents = win.elements.filter(element => element.kind === 'button').map(element => element.content);
  assert.deepEqual(contents, ['result.again', 'result.next', 'result.home', 'result.double']);
  assert.deepEqual(contents.map(resultButtonId), ['again', 'next', 'home', 'double']);
  assert.equal(resultButtonId('result.won'), null);
});

test('results: a tap on a shown button returns its action', () => {
  const won = { kind: 'won', mission: 19 } as const;
  assert.equal(resultTap(won, true, { x: 360, y: 928 }), 'again');
  assert.equal(resultTap(won, false, { x: 360, y: 1048 }), 'next');
  assert.equal(resultTap(won, false, { x: 230, y: 1160 }), 'home');
  assert.equal(resultTap(won, true, { x: 490, y: 1160 }), 'double');
  assert.equal(resultTap(won, false, { x: 490, y: 1160 }), null);
  assert.equal(resultTap({ ...won, mission: 20 }, true, { x: 360, y: 1048 }), null);
  assert.equal(resultTap({ ...won, mission: 21 }, true, { x: 360, y: 1048 }), null);
  assert.equal(resultTap(won, true, { x: 360, y: 615 }), null);
  assert.equal(resultTap(won, true, { x: 5, y: 5 }), null);
});

test('results: double coins hides when no hook is given', () => {
  const won = { kind: 'won', mission: 19 } as const;
  const hasDouble = (screen: ReturnType<typeof resultScreen>) => screen.elements.some(
    element => element.kind === 'button' && element.content === 'result.double',
  );
  assert.equal(hasDouble(resultScreen(won)), false);
  assert.equal(hasDouble(resultScreen(won, {})), false);
  assert.equal(hasDouble(resultScreen(won, { onDouble: () => assert.fail('rendering cannot invoke the hook') })), true);
});

test('results: lost offers again and home only', () => {
  const lost = { kind: 'lost', mission: 19 } as const;
  assert.deepEqual(buttonsFor(lost, false), ['again', 'home']);
  assert.deepEqual(buttonsFor(lost, true), ['again', 'home']);

  const screen = SCREENS.find(screen => screen.id === 'lose');
  assert.ok(screen);
  const buttons = screen.elements.filter(element => element.kind === 'button');
  assert.deepEqual(buttons.map(button => button.content), ['result.again', 'result.home']);
  const [again, home] = buttons;
  assert.ok(again && home);
  assert.equal(again.w, 500);
  assert.equal(again.h, 130);
  assert.ok(again.w * again.h > home.w * home.h);

  assert.equal(resultTap(lost, true, { x: 360, y: 825 }), 'again');
  assert.equal(resultTap(lost, true, { x: 360, y: 960 }), 'home');
  assert.equal(resultTap(lost, true, { x: 360, y: 1048 }), null);
  assert.equal(resultTap(lost, true, { x: 490, y: 1160 }), null);
});
