import assert from 'node:assert/strict';
import { test } from 'node:test';
import { loadScreens, SCREENS } from '../../src/app/screens.ts';

const element = { kind: 'panel', x: 20, y: 60, w: 320, h: 200, content: 'Valley view' };
const screen = { id: 'title', title: 'Sherdil', how: 'Open the mission list from the title.', elements: [element] };

test('screens: loader rejects an unknown kind', () => {
  const unknown = loadScreens([{ ...screen, elements: [{ ...element, kind: 'slider' }] }]);
  assert.equal(unknown.kind, 'error');
  assert.match(unknown.message, /screen\[0\].*title.*element\[0\].*slider/);

  const absent = loadScreens([{ title: screen.title, how: screen.how, elements: [element] }]);
  assert.equal(absent.kind, 'error');
  assert.match(absent.message, /screen\[0\].*id/);

  const wrongContent = loadScreens([{ ...screen, elements: [{ ...element, content: 123 }] }]);
  assert.equal(wrongContent.kind, 'error');
  assert.match(wrongContent.message, /screen\[0\].*title.*element\[0\].*content/);
  assert.deepEqual(loadScreens([screen]), { kind: 'ok', screens: [screen] });
});

test('screens: loader rejects a box off screen', () => {
  for (const box of [{ x: 700, w: 100 }, { h: 0 }, { x: -1 }, { y: 1250, h: 100 }]) {
    const result = loadScreens([{ ...screen, elements: [{ ...element, ...box }] }]);
    assert.equal(result.kind, 'error');
    assert.match(result.message, /title.*element\[0\].*box/);
  }
  const duplicate = loadScreens([screen, screen]);
  assert.equal(duplicate.kind, 'error');
  assert.match(duplicate.message, /screen\[1\].*title.*duplicate id/);
  assert.equal(loadScreens([{ ...screen, elements: [{ ...element, x: 400, y: 1080 }] }]).kind, 'ok');
});

test('screens: the shipped list loads', () => {
  assert.equal(SCREENS.length, 22);
  const title = SCREENS.find(definition => definition.id === 'title');
  assert.ok(title?.elements.some(item => item.kind === 'text' && item.content === 'app.title'));
  assert.ok(SCREENS.some(definition => definition.id === 'hud'));
  assert.ok(SCREENS.some(definition => definition.id === 'settings'));
});
