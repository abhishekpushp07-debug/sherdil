import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fitText } from '../../src/app/fitText.ts';

const measure = (text: string, size: number) => Array.from(text).length * size;

test('fitText: shrinks down to 80 percent', () => {
  assert.deepEqual(fitText(measure, 'Long', 74, 20), { size: 18, lines: ['Long'] });
  assert.deepEqual(fitText(measure, 'Long', 67.5, 21), { size: 21 * 0.8, lines: ['Long'] });
});
