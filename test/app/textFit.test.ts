import assert from 'node:assert/strict';
import { test } from 'node:test';
import { overflows } from '../../tools/text-fit.ts';

const measure = (text: string, size: number) => Array.from(text).length * size;

test('textFit: reports overflow', () => {
  assert.equal(overflows(measure, 'a b', { w: 11, h: 13 }, 30), true);
  assert.equal(overflows(measure, 'W', { w: 4, h: 80 }, 12), true);
  assert.equal(overflows(measure, 'a b', { w: 200, h: 100 }, 30), false);
  assert.equal(overflows(measure, 'a', { w: 11, h: 13 }, 30), false);
  assert.equal(overflows(measure, '', { w: 0, h: 0 }, 30), false);
});
