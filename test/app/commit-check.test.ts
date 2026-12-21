import assert from 'node:assert/strict';
import { test } from 'node:test';
import { checkMessage } from '../../tools/commit-check.ts';

test('commit-check: accepts a pocket title', () => {
  assert.deepEqual(checkMessage('P014.07: Hit-test buttons'), { ok: true });
  assert.deepEqual(checkMessage(`P014.07: Hit-test buttons\n\n${'Body '.repeat(30)}`), { ok: true });
});

test('commit-check: rejects bad messages', () => {
  const malformed = { ok: false, reason: 'Expected a pocket ID in P000.00: format' };
  assert.deepEqual(checkMessage('Hit-test buttons'), malformed);
  assert.deepEqual(checkMessage('P014x07: Hit-test buttons'), malformed);
  assert.deepEqual(checkMessage('P014.07:   '), { ok: false, reason: 'Title is empty' });
  assert.deepEqual(checkMessage(`P014.07: ${'a'.repeat(64)}`), { ok: false, reason: 'First line exceeds 72 characters' });
  assert.deepEqual(checkMessage(`P014.07: ${'a'.repeat(63)}`), { ok: true });
  assert.deepEqual(checkMessage('P014.07: Update receipt (golden re-recorded, fixture corrected)'), { ok: true });
});
