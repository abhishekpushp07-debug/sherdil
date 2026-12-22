import assert from 'node:assert/strict';
import { test } from 'node:test';
import { loadScreens } from '../../src/app/screens.ts';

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
