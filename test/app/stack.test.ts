import assert from 'node:assert/strict';
import { test } from 'node:test';
import { FADE_MS, fadeAlpha, pop, push, replace, top, type Stack } from '../../src/app/stack.ts';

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

test('stack: fade finishes at 120 ms', () => {
  assert.equal(FADE_MS, 120);
  assert.equal(fadeAlpha(-20), 0);
  assert.equal(fadeAlpha(0), 0);
  assert.equal(fadeAlpha(60), 0.5);
  assert.equal(fadeAlpha(120), 1);
  assert.equal(fadeAlpha(300), 1);
});
