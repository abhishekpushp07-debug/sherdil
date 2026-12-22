import assert from 'node:assert/strict';
import { test } from 'node:test';
import type { NetResult } from '../../src/platform/net.ts';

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
