import assert from 'node:assert/strict';
import { test } from 'node:test';
import { worldRuns } from '../../src/app/pause.ts';

test('pause: only running lets the world move', () => {
  assert.equal(worldRuns({ kind: 'running' }), true);
  assert.equal(worldRuns({ kind: 'paused' }), false);
  assert.equal(worldRuns({ kind: 'confirm' }), false);
  assert.equal(worldRuns({ kind: 'countdown', seconds: 3 }), false);
});
