import assert from 'node:assert/strict';
import { test } from 'node:test';
import { backTarget, focusOrder, hitTest, loadScreens, pressScale, SCREENS, type ScreenDef } from '../../src/app/screens.ts';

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

test('screens: a touch inside a button returns its id', () => {
  const page: ScreenDef = {
    ...screen,
    elements: [
      { ...element, kind: 'button', content: 'lower' },
      { ...element, kind: 'button', x: 60, content: 'upper' },
      { ...element, kind: 'text', content: 'overlaid label' },
      { ...element, y: 300, kind: 'list', content: 'missions' },
      { ...element, y: 560, kind: 'text', content: 'standalone text' },
    ],
  };
  assert.equal(hitTest(page, 30, 80), 'lower');
  assert.equal(hitTest(page, 120, 100), 'upper');
  assert.equal(hitTest(page, 120, 330), 'missions');
  assert.equal(hitTest(page, 120, 600), null);
  assert.equal(hitTest(page, 10, 650), null);
});

test('screens: press dips and recovers', () => {
  for (const elapsed of [-1, 0, 80, 200, NaN, Infinity]) assert.equal(pressScale(elapsed), 1);
  assert.equal(pressScale(20), 0.96);
  assert.ok(pressScale(10) > pressScale(20) && pressScale(10) < 1);
  assert.ok(pressScale(60) > pressScale(40));
});

test('screens: press is 96 percent then full at 80 ms', () => {
  assert.equal(pressScale(-20), 1);
  assert.equal(pressScale(20), 0.96);
  assert.ok(pressScale(79) >= 0.96 && pressScale(79) < 1);
  assert.equal(pressScale(80), 1);
  assert.equal(pressScale(120), 1);
});

test('screens: back picks the back button', () => {
  const back = { ...element, kind: 'button', y: 400, content: 'menu.back' } as const;
  const page: ScreenDef = {
    ...screen,
    elements: [
      back,
      { ...element, kind: 'list', x: 210, y: 90, content: 'missions' },
      { ...element, kind: 'button', x: 20, y: 90, content: 'menu.play' },
      { ...element, kind: 'text', content: 'label' },
      { ...element, kind: 'panel', content: 'frame' },
      { ...element, kind: 'bar', content: 'hp' },
      { ...element, kind: 'icon', content: 'mark' },
    ],
  };
  assert.equal(backTarget(page), 'menu.back');
  assert.equal(backTarget({ ...page, elements: [{ ...back, kind: 'text' }] }), null);
  assert.deepEqual(focusOrder(page), ['menu.play', 'missions', 'menu.back']);
  assert.equal(page.elements[0], back);
});
