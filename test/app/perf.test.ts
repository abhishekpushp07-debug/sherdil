import assert from 'node:assert/strict';
import { test } from 'node:test';
import { addSample, summary, type PerfWindow } from '../../src/app/perf.ts';

test('perf window: average and worst of known samples', () => {
  const numbers: PerfWindow = Array.from({ length: 20 }, (_, i) => 20 - i);
  const before = [...numbers];
  assert.deepEqual(summary(numbers), { avg: 10.5, p95: 19 });
  assert.deepEqual(numbers, before);
  assert.deepEqual(summary([]), { avg: 0, p95: 0 });
  assert.deepEqual(summary([7]), { avg: 7, p95: 7 });
  const full = Array.from({ length: 120 }, (_, i) => i);
  const next = addSample(full, 120);
  assert.equal(next.length, 120);
  assert.equal(next[0], 1);
  assert.equal(next.at(-1), 120);
  assert.equal(full[0], 0);
  assert.equal(addSample(full, -1), full);
  assert.equal(addSample(full, Infinity), full);
});
