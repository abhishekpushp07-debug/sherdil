import assert from 'node:assert/strict';
import { test } from 'node:test';
import { buttonsFor, resultButtonId } from '../../src/app/result-buttons.ts';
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
