import assert from 'node:assert/strict';
import { test } from 'node:test';
import { report } from '../../tools/phase-report.ts';

test('phase-report: counts done and blocked', () => {
  const tasks = [
    '- [x] S010.01 [SOL] [T5] First pocket',
    '- [x] S010.02 [SOL] [T1] Second pocket',
    '- [ ] S010.03 [SOL] [T0] Third pocket',
  ].join('\n');
  const alsoOpen = tasks + '\n- [ ] S010.04 [SOL] [T5] Fourth pocket';
  const blockedNote = 'S010.03 is blocked. S010.01 was blocked previously. S099.01 is unrelated.';
  const { done, open, blocked } = report(alsoOpen, blockedNote);

  assert.deepEqual(done, ['S010.01', 'S010.02']);
  assert.deepEqual(open, ['S010.04']);
  assert.deepEqual(blocked, ['S010.03']);
  assert.deepEqual(report(tasks, '').open, ['S010.03']);
  assert.deepEqual(report(tasks, '').blocked, []);
});

test('phase-report: lists checks of ticked pockets', () => {
  const rows = [
    ['x', 'npm run check'],
    ['x', 'npm run check'],
    ['x', 'LOOK: Open the template.'],
    ['x', 'LOOK: Open the second template.'],
    ['x', 'YOU: Check touch controls on a phone.'],
    [' ', 'npm run typecheck'],
  ];
  const ids = rows.map((_, index) => `S010.0${index + 1}`);
  const checklist = rows.map(([mark], index) => `- [${mark}] ${ids[index]} [SOL] [T0] Sample`).join('\n');
  const blocks = rows.map(([, check], index) => `### ${ids[index]}  Sample   [SOL] [T0]\nCheck:  ${check}`).join('\n\n');

  assert.deepEqual(report(`${checklist}\n\n${blocks}`, '').checks, { 'npm run check': 2, LOOK: 2, YOU: 1 });
});
