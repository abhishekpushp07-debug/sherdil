import assert from 'node:assert/strict';
import { test } from 'node:test';
import { startupMs, startupText } from '../../src/app/startup.ts';

test('startup: cold time', () => {
  assert.equal(startupMs(100, 850), 750);
  assert.equal(startupText(100, 850), 'cold start: 750 ms');
  assert.equal(startupMs(100, 850.6), 751);
  assert.equal(startupMs(100, 99), 0);
  assert.equal(startupMs(100, Infinity), 0);
});
