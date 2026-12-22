import assert from 'node:assert/strict';
import { test } from 'node:test';
import { isDev, watchPage } from '../../src/platform/page.ts';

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
