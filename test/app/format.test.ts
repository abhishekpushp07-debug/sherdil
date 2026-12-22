import assert from 'node:assert/strict';
import { test } from 'node:test';
import { clockText } from '../../src/app/format.ts';

test('format: time is m:ss', () => {
  assert.equal(clockText(-3), '0:00');
  assert.equal(clockText(0), '0:00');
  assert.equal(clockText(59.9), '0:59');
  assert.equal(clockText(65.9), '1:05');
  assert.equal(clockText(600), '10:00');
  assert.equal(clockText(3605), '60:05');
  assert.equal(clockText(NaN), '0:00');
  assert.equal(clockText(Infinity), '0:00');
});
