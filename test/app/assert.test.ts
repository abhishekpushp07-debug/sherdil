import assert from 'node:assert/strict';
import { test } from 'node:test';
import { assertNever } from '../../src/core/assert.ts';

test('assert: assertNever throws with the value', () => {
  const bad = { kind: 'unknown', id: 37 };
  assert.throws(() => assertNever(bad as unknown as never), (error: unknown) =>
    error instanceof Error && error.message.includes(JSON.stringify(bad)));
});
