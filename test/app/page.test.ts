import assert from 'node:assert/strict';
import { test } from 'node:test';
import { isDev, readScreen, watchContext, watchPage, watchSize } from '../../src/platform/page.ts';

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
