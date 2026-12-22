import assert from 'node:assert/strict';
import { test } from 'node:test';
import { toLogical } from '../../src/app/viewport.ts';
import { isDev, padAxes, readScreen, watchBack, watchContext, watchPage, watchPointers, watchSize, type PagePointer } from '../../src/platform/page.ts';

test('page: blur and hidden call onAway', () => {
  const win = new EventTarget();
  const doc = Object.assign(new EventTarget(), { hidden: false });
  const calls: string[] = [];
  watchPage(win, doc, () => calls.push('away'), () => calls.push('back'));

  win.dispatchEvent(new Event('blur'));
  doc.hidden = true;
  doc.dispatchEvent(new Event('visibilitychange'));
  win.dispatchEvent(new Event('focus'));
  assert.deepEqual(calls, ['away', 'away']);

  doc.hidden = false;
  doc.dispatchEvent(new Event('visibilitychange'));
  win.dispatchEvent(new Event('focus'));
  assert.deepEqual(calls, ['away', 'away', 'back', 'back']);

  calls.length = 0;
  win.dispatchEvent(new Event('pagehide'));
  win.dispatchEvent(new Event('focus'));
  doc.dispatchEvent(new Event('visibilitychange'));
  assert.deepEqual(calls, ['away']);
  win.dispatchEvent(new Event('pageshow'));
  assert.deepEqual(calls, ['away', 'back']);

  win.dispatchEvent(new Event('pagehide'));
  doc.hidden = true;
  win.dispatchEvent(new Event('pageshow'));
  assert.deepEqual(calls, ['away', 'back', 'away']);
  doc.hidden = false;
  doc.dispatchEvent(new Event('visibilitychange'));
  assert.deepEqual(calls, ['away', 'back', 'away', 'back']);
});

test('page: dev mode needs dev=1', () => {
  assert.equal(isDev('?dev=1'), true);
  for (const query of ['', '?dev=0', '?dev=01', '?dev=true', '?debug=1', '?note=dev%3D1']) {
    assert.equal(isDev(query), false, query);
  }
});

test('page: reads size, ratio and insets', () => {
  const win = { innerWidth: 393, innerHeight: 852, devicePixelRatio: 2.5 };
  const properties = new Map([['--sat', '24px'], ['--sar', '3.5px'], ['--sab', '18px'], ['--sal', '7px']]);
  const style = { getPropertyValue: (name: string) => properties.get(name) ?? '' };
  assert.deepEqual(readScreen(win, style), {
    width: 393, height: 852, ratio: 2.5,
    insets: { top: 24, right: 3.5, bottom: 18, left: 7 },
  });

  properties.clear();
  properties.set('--sat', 'unset');
  properties.set('--sab', 'Infinity');
  assert.deepEqual(readScreen(win, style).insets, { top: 0, right: 0, bottom: 0, left: 0 });
});

test('page: resize and rotate call back', () => {
  const visualViewport = new EventTarget();
  const win = Object.assign(new EventTarget(), { visualViewport });
  const calls: string[] = [];
  watchSize(win, () => calls.push('changed'));

  win.dispatchEvent(new Event('resize'));
  assert.equal(calls.length, 1);
  win.dispatchEvent(new Event('orientationchange'));
  assert.equal(calls.length, 2);
  visualViewport.dispatchEvent(new Event('resize'));
  assert.equal(calls.length, 3);

  for (const headless of [new EventTarget(), Object.assign(new EventTarget(), { visualViewport: null })]) {
    let resizeCount = 0;
    watchSize(headless, () => resizeCount++);
    headless.dispatchEvent(new Event('resize'));
    headless.dispatchEvent(new Event('orientationchange'));
    assert.equal(resizeCount, 2);
  }
});

test('page: context lost and restored are reported', () => {
  const canvas = new EventTarget();
  const calls: string[] = [];
  watchContext(canvas, () => calls.push('lost'), () => calls.push('restored'));

  for (let i = 0; i < 2; i++) {
    calls.length = 0;
    const lost = new Event('contextlost', { cancelable: true });
    canvas.dispatchEvent(lost);
    assert.equal(lost.defaultPrevented, false);
    assert.deepEqual(calls, ['lost']);
    canvas.dispatchEvent(new Event('contextrestored'));
    assert.deepEqual(calls, ['lost', 'restored']);
  }
});

test('page: pointers arrive as stick events', () => {
  const captured: number[] = [];
  const canvas = Object.assign(new EventTarget(), { setPointerCapture: (id: number) => captured.push(id) });
  const events: PagePointer[] = [];
  const view = { scale: 2, x: 10, y: 20 };
  watchPointers(canvas, (x, y) => toLogical(view, x, y), event => events.push(event));
  const fire = (type: string, id: number, x: number, y: number, button = 0, pointerType = 'mouse') =>
    canvas.dispatchEvent(Object.assign(new Event(type), { pointerId: id, clientX: x, clientY: y, button, pointerType }));

  fire('pointerdown', 1, 14, 24, 2);
  fire('pointermove', 1, 14, 24);
  fire('pointerdown', 2, 14, 24);
  fire('pointermove', 2, 6, 16);
  fire('pointerup', 2, 20, 30);
  fire('lostpointercapture', 2, 0, 0);
  fire('pointerdown', 3, 18, 26, -1, 'touch');
  fire('pointercancel', 3, 22, 32);
  assert.deepEqual(captured, [2, 3]);
  assert.deepEqual(events, [
    { kind: 'down', id: 2, x: 2, y: 2 },
    { kind: 'move', id: 2, x: -2, y: -2 },
    { kind: 'up', id: 2, x: 5, y: 5 },
    { kind: 'down', id: 3, x: 4, y: 3 },
    { kind: 'cancel', id: 3, x: 6, y: 6 },
  ]);

  fire('pointerdown', 4, 20, 30);
  fire('pointermove', 4, 22, 34);
  view.scale = 0;
  fire('pointermove', 4, 24, 36);
  fire('pointerup', 4, 24, 36);
  fire('pointerdown', 5, 22, 34);
  view.scale = 2;
  fire('pointerdown', 6, 26, 40);
  fire('lostpointercapture', 6, 0, 0);
  fire('pointerup', 6, 26, 40);
  assert.deepEqual(captured, [2, 3, 4, 6]);
  assert.deepEqual(events.slice(5), [
    { kind: 'down', id: 4, x: 5, y: 5 },
    { kind: 'move', id: 4, x: 6, y: 7 },
    { kind: 'up', id: 4, x: 6, y: 7 },
    { kind: 'down', id: 6, x: 8, y: 10 },
    { kind: 'cancel', id: 6, x: 8, y: 10 },
  ]);
});

test('page: reads the first gamepad axes', () => {
  const axes = [0.5, -0.25];
  const nav = {
    getGamepads() {
      assert.equal(this, nav);
      return [null, { connected: false, axes: [1] }, { connected: true, axes }, { connected: true, axes: [-1] }];
    },
  };
  assert.deepEqual(padAxes(nav), axes);
  assert.deepEqual(padAxes({ getGamepads: () => [null, { connected: false, axes: [1] }] }), []);
  assert.deepEqual(padAxes({}), []);
  assert.deepEqual(padAxes(), []);
  assert.deepEqual(padAxes({ getGamepads() { throw new Error('Gamepad access blocked'); } }), []);
});

test('page: escape and back call onBack', () => {
  const win = new EventTarget();
  let calls = 0;
  watchBack(win, () => calls++);
  const key = (type: string, name: string) => win.dispatchEvent(Object.assign(new Event(type), { key: name }));
  key('keydown', 'Escape');
  assert.equal(calls, 1);
  key('keydown', 'GoBack');
  assert.equal(calls, 2);
  key('keyup', 'Escape');
  key('keydown', 'Backspace');
  win.dispatchEvent(new Event('keydown'));
  assert.equal(calls, 2);
});
