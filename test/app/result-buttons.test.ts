import assert from 'node:assert/strict';
import { test } from 'node:test';
import { buttonsFor } from '../../src/app/result-buttons.ts';

test('results: won buttons change with the mission', () => {
  assert.deepEqual(buttonsFor({ kind: 'won', mission: 19 }, true), ['again', 'next', 'home', 'double']);
  assert.deepEqual(buttonsFor({ kind: 'won', mission: 19 }, false), ['again', 'next', 'home']);
  assert.deepEqual(buttonsFor({ kind: 'won', mission: 20 }, true), ['again', 'home', 'double']);
  assert.deepEqual(buttonsFor({ kind: 'won', mission: 21 }, true), ['again', 'home', 'double']);
});
