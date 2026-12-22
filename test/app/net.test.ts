import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { offlineNet, type NetResult } from '../../src/platform/net.ts';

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
    offlineNet.topScores('endless_week', 21, '2026-12-21', 10),
    offlineNet.claimDaily(),
  ]);
  assert.equal(results.length, 5);
  for (const result of results) assert.deepEqual(result, { kind: 'offline' });
});
