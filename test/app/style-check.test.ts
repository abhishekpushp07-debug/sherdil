import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { findFaults } from '../../tools/style-check.ts';

test('style-check: finds faults', () => {
  assert.deepEqual(findFaults('first\n\tsecond\n'), ['2: tab character']);
  assert.deepEqual(findFaults('first\r\n'), ['1: CRLF line ending']);
  assert.deepEqual(findFaults('first\nsecond'), ['2: missing final newline']);
  assert.deepEqual(findFaults('first\n  second\n'), []);

  const conventions = readFileSync(new URL('../../docs/CONVENTIONS.md', import.meta.url), 'utf8');
  assert.match(conventions, /^## Editor$/m);
});
