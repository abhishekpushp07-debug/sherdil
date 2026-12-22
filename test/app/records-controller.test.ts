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
