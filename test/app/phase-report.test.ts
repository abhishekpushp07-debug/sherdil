import assert from 'node:assert/strict';
import { test } from 'node:test';
import { report } from '../../tools/phase-report.ts';

test('phase-report: counts done and blocked', () => {
  const tasks = [
    '- [x] P010.01 [SOL] [T5] First pocket',
    '- [x] P010.02 [SOL] [T1] Second pocket',
    '- [ ] P010.03 [SOL] [T0] Third pocket',
  ].join('\n');
  const alsoOpen = tasks + '\n- [ ] P010.04 [SOL] [T5] Fourth pocket';
  const blockedNote = 'P010.03 is blocked. P010.01 was blocked previously. P099.01 is unrelated.';
  const { done, open, blocked } = report(alsoOpen, blockedNote);

  assert.deepEqual(done, ['P010.01', 'P010.02']);
  assert.deepEqual(open, ['P010.04']);
  assert.deepEqual(blocked, ['P010.03']);
  assert.deepEqual(report(tasks, '').open, ['P010.03']);
  assert.deepEqual(report(tasks, '').blocked, []);
});
