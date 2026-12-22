import assert from 'node:assert/strict';
import { test } from 'node:test';
import { push, top, type Stack } from '../../src/app/stack.ts';

test('stack: push puts a screen on top', () => {
  const home: Stack = Object.freeze(['home']);
  const opened = push(home, 'shop');
  assert.deepEqual(home, ['home']);
  assert.deepEqual(opened, ['home', 'shop']);
  assert.equal(top(opened), 'shop');

  const repeated = push(opened, 'shop');
  assert.deepEqual(repeated, ['home', 'shop']);
  assert.notEqual(repeated, opened);
});
