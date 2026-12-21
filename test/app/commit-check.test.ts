import assert from 'node:assert/strict';
import { test } from 'node:test';
import { checkMessage } from '../../tools/commit-check.ts';

test('commit-check: accepts a pocket title', () => {
  assert.deepEqual(checkMessage('P014.07: Hit-test buttons'), { ok: true });
  assert.deepEqual(checkMessage(`P014.07: Hit-test buttons\n\n${'Body '.repeat(30)}`), { ok: true });
});
