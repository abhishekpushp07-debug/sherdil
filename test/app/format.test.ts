import assert from 'node:assert/strict';
import { test } from 'node:test';
import { clockText, numberText } from '../../src/app/format.ts';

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

test('format: numbers group with commas', () => {
  assert.equal(numberText(999), '999');
  assert.equal(numberText(1500), '1,500');
  assert.equal(numberText(123456), '1,23,456');
  assert.equal(numberText(-1500), '-1,500');
  assert.equal(numberText(-123456.75), '-1,23,456.75');
  assert.equal(numberText(1e21), ['1', ...Array<string>(9).fill('00'), '000'].join(','));
  assert.equal(numberText(1e-7), '0.0000001');
  assert.equal(numberText(NaN), '0');
});
