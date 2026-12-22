import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fitText } from '../../src/app/fitText.ts';

const measure = (text: string, size: number) => Array.from(text).length * size;

test('fitText: shrinks down to 80 percent', () => {
  assert.deepEqual(fitText(measure, 'Long', 74, 20), { size: 18, lines: ['Long'] });
  assert.deepEqual(fitText(measure, 'Long', 67.5, 21), { size: 21 * 0.8, lines: ['Long'] });
});

test('fitText: wraps after shrinking', () => {
  const wrapped = fitText(measure, 'one two three four', 128, 20);
  assert.deepEqual(wrapped, { size: 16, lines: ['one two', 'three', 'four'] });
  assert.ok(wrapped.lines.every(line => measure(line, wrapped.size) <= 128));

  assert.deepEqual(fitText(measure, 'abcdefgh', 48, 20), { size: 16, lines: ['abc', 'def', 'gh'] });
  const hindi = fitText(measure, 'किकिकि', 32, 20);
  assert.deepEqual(hindi, { size: 16, lines: ['कि', 'कि', 'कि'] });
  assert.ok(hindi.lines.every(line => measure(line, hindi.size) <= 32));
});
