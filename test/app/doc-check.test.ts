import assert from 'node:assert/strict';
import test from 'node:test';
import { missingDocs } from '../../tools/doc-check.ts';

test('doc-check: lists a type without a comment', () => {
  const text = [
    '/** An alias for a text value. */',
    'export type Documented = string;',
    '// Section heading',
    'export type Missing = number;',
  ].join('\r\n');
  assert.deepEqual(missingDocs(text), ['Missing']);
});
