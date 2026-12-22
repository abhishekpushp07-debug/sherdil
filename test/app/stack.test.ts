import assert from 'node:assert/strict';
import { test } from 'node:test';
import { pop, push, replace, top, type Stack } from '../../src/app/stack.ts';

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

test('stack: pop never empties', () => {
  const home: Stack = Object.freeze(['home']);
  const atRoot = pop(home);
  assert.deepEqual(atRoot, ['home']);
  assert.notEqual(atRoot, home);
  assert.deepEqual(replace(home, 'settings'), ['settings']);

  const stack: Stack = Object.freeze(['home', 'shop', 'details']);
  assert.deepEqual(pop(stack), ['home', 'shop']);
  assert.deepEqual(replace(stack, 'settings'), ['home', 'shop', 'settings']);
  assert.deepEqual(stack, ['home', 'shop', 'details']);
});
