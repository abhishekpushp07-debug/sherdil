import assert from 'node:assert/strict';
import { test } from 'node:test';
import { tr } from '../../src/core/data/strings.ts';
import { createRecordsController } from '../../src/app/records-controller.ts';
import { dispatch, tap, type RouterState } from '../../src/app/router.ts';
import { newSave } from '../../src/app/save.ts';
import { scriptedNet } from '../../src/platform/net.ts';
import { memoryStorage } from '../../src/platform/storage.ts';
import { fakeCanvas } from './fake-canvas.ts';

test('records controller: close and reopen restores the last tab and choice', async () => {
  const save = newSave();
  const storage = memoryStorage();
  const net = scriptedNet({ board: { kind: 'ok', rows: [{ place: 1, name: 'Hill Watch', value: 132 }] } });
  const sounds: string[] = [];
  const records = createRecordsController({
    getSave: () => save, t: tr(2), net, storage, now: () => Date.UTC(2026, 11, 22),
    invalidate() {}, routeSound: sound => sounds.push(sound),
  });
  const controllers = {
    home: { enter() {}, leave() {}, action: () => ({ kind: 'push', id: 'records' } as const) },
    records,
  };
  const home: RouterState = { stack: ['home'], controllers };
  const open = tap(home, 100, 1000, 0);
  assert.deepEqual(open.stack, ['home', 'records']);
  assert.equal(dispatch(open, 'records.touch', 100, 1000), open);
  assert.equal(net.calls.length, 1);
  assert.equal(dispatch(open, 'records.touch', 415, 135), open);
  assert.equal(dispatch(open, 'records.touch', 649, 210), open);
  assert.deepEqual(sounds, ['tap', 'tap']);
  const closed = dispatch(open, 'menu.back');
  assert.deepEqual(closed.stack, ['home']);
  await new Promise<void>(resolve => setImmediate(resolve));
  assert.equal(storage.get('sher-choti-boards-v1'), null);
  const reopened = tap(closed, 100, 1000, 500);
  assert.deepEqual(reopened.stack, ['home', 'records']);
  const calls = net.calls.map(call => call.name === 'board' ? call.args[0].board : call.name);
  assert.deepEqual(calls, ['time', 'endless_week', 'endless', 'endless']);
  await new Promise<void>(resolve => setImmediate(resolve));
  const { c } = fakeCanvas();
  const labels: string[] = [];
  c.fillText = text => { labels.push(text); };
  records.draw?.(c, 600);
  assert.ok(labels.includes('All-time') && labels.includes('Hill Watch'));
  assert.deepEqual(dispatch(reopened, 'records.touch', 90, 1230).stack, ['home']);
});

test('records controller: refused edits never reach storage or the adapter', () => {
  const save = newSave();
  const net = scriptedNet();
  let text: string | null = null;
  let reject = true;
  const writes: string[] = [];
  const sounds: string[] = [];
  const t = tr(2);
  const records = createRecordsController({
    getSave: () => save, t, net, storage: memoryStorage(), now: () => Date.UTC(2026, 11, 22),
    invalidate() {}, routeSound: sound => sounds.push(sound), ask: () => text,
    writeName(name) {
      writes.push(name);
      if (reject) return false;
      save.name = name;
      return true;
    },
  });
  const { c } = fakeCanvas();
  const labels: string[] = [];
  c.fillText = label => { labels.push(label); };
  function edit(response: string | null) {
    text = response;
    labels.length = 0;
    records.action('records.touch', 600, 1128);
    records.draw?.(c, 200);
  }
  records.enter();
  edit('ab');
  assert.ok(labels.includes(t('records.nameLength')));
  edit(null);
  assert.ok(!labels.includes(t('records.nameLength')) && labels.includes('Fauji'));
  assert.deepEqual(writes, []);
  edit('Hill Watch');
  assert.ok(labels.includes(t('save.unavailable')) && labels.includes('Fauji'));
  assert.deepEqual(writes, ['Hill Watch']);
  assert.equal(net.calls.every(call => call.name === 'board'), true);
  reject = false;
  edit('  Hill   Watch  ');
  assert.ok(labels.includes('Hill Watch') && !labels.includes(t('save.unavailable')));
  assert.deepEqual(writes, ['Hill Watch', 'Hill Watch']);
  assert.deepEqual(net.calls.filter(call => call.name === 'setName').map(call => call.args[0]), ['Hill Watch']);
  edit('Hill Watch');
  assert.equal(writes.length, 2);
  assert.deepEqual(sounds, ['locked', 'tap', 'locked', 'tap', 'tap']);
});

test('records controller: cancelling a hidden drag frees the tab controls', () => {
  const net = scriptedNet();
  const records = createRecordsController({
    getSave: newSave, t: tr(2), net, storage: memoryStorage(), now: () => Date.UTC(2026, 11, 22),
    invalidate() {}, routeSound() {},
  });
  records.enter();
  records.pointer({ kind: 'down', x: 130, y: 550, id: 1 });
  records.action('records.touch', 412, 135);
  assert.equal(net.calls.length, 1);
  records.cancelPointer();
  records.pointer({ kind: 'move', x: 130, y: 340, id: 1 });
  records.action('records.touch', 412, 135);
  assert.equal(net.calls.length, 2);
  assert.deepEqual(net.calls[1], { name: 'board', args: [{ board: 'endless_week', mission: 21, week: '2026-12-21', limit: 50 }] });
});

test('records controller: wheel and keys move the same fifty rows without another fetch', async () => {
  const rows = Array.from({ length: 50 }, (_, i) => ({ name: 'Guest ' + (i + 1), place: i + 1, value: i + 2 }));
  const net = scriptedNet({ board: { kind: 'ok', rows } });
  const board = createRecordsController({
    getSave: () => newSave(), t: tr(2), net, storage: memoryStorage(),
    now: () => Date.UTC(2026, 11, 22), invalidate() {}, routeSound() {},
  });
  board.enter();
  await new Promise(resolve => setImmediate(resolve));
  const { c } = fakeCanvas(), labels: string[] = [];
  c.fillText = label => labels.push(label);
  board.scroll(9000);
  board.draw!(c, 0);
  assert.ok(labels.includes('Guest 50') && !labels.includes('Guest 1') && labels.includes('Fauji'));
  board.key('Home', false);
  labels.length = 0;
  board.draw!(c, 0);
  assert.ok(labels.includes('Guest 1') && !labels.includes('Guest 50') && labels.includes('Fauji'));
  assert.equal(net.calls.length, 1);
});
