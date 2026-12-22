import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { offlineNet, scriptedNet, type NetResult } from '../../src/platform/net.ts';

function kindName(result: NetResult<unknown>): string {
  switch (result.kind) {
    case 'ok': return 'ok';
    case 'offline': return 'offline';
    case 'refused': return 'refused';
  }
}

test('net: result kinds are covered', () => {
  assert.equal(kindName({ kind: 'ok', data: -2 }), 'ok');
  assert.equal(kindName({ kind: 'offline' }), 'offline');
  assert.equal(kindName({ kind: 'refused', reason: 'save too large' }), 'refused');
});

test('net: offline answers all five', async () => {
  const results = await Promise.all([
    offlineNet.savePut(2, newSave()),
    offlineNet.loadSave(),
    offlineNet.submitScore('kills', 1, 140),
    offlineNet.board({ board: 'endless_week', mission: 21, week: '2026-12-21' }),
    offlineNet.claimDaily(),
  ]);
  assert.equal(results.length, 5);
  assert.deepEqual(results.map(result => result.kind), ['offline','offline','offline','fail','offline']);
});

test('net: scripted fake records calls', async () => {
  const data = newSave();
  const save = { kind: 'ok', data: -2 } as const;
  const load = { kind: 'ok', data: null } as const;
  const score = { kind: 'refused', reason: 'board closed' } as const;
  const top = { kind: 'ok' as const, rows: [{ place: 1, name: 'Training Pilot', value: 140 }] };
  const net = scriptedNet({ savePut: save, loadSave: load, submitScore: score, board: top });

  assert.deepEqual(await net.savePut(1, data), save);
  assert.deepEqual(await net.loadSave(), load);
  assert.deepEqual(await net.submitScore('kills', 1, 140), score);
  assert.deepEqual(await net.board({ board: 'kills', mission: 1, week: '1970-01-05' }), top);
  assert.deepEqual(await net.claimDaily(), { kind: 'offline' });
  assert.deepEqual(net.calls, [
    { name: 'savePut', args: [1, data] },
    { name: 'loadSave', args: [] },
    { name: 'submitScore', args: ['kills', 1, 140] },
    { name: 'board', args: [{ board: 'kills', mission: 1, week: '1970-01-05', limit: 50 }] },
    { name: 'claimDaily', args: [] },
  ]);
});
