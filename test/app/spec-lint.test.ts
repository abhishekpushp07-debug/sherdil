import assert from 'node:assert/strict';
import { test } from 'node:test';
import { lint } from '../../tools/spec-lint.ts';

const phase = 'P010';

function sample(count = 25): string {
  const ids = Array.from({ length: count }, (_, index) => `${phase}.${String(index + 1).padStart(2, '0')}`);
  const checklist = ids.map((id) => `- [ ] ${id} [SOL] [T1] Sample pocket`).join('\n');
  const cards = ids.map((id) => [
    `### ${id}  Sample pocket   [SOL] [T1]`,
    'Goal:   A complete card can be checked.',
    'Read:   docs/POCKET_PROTOCOL.md',
    'Change: tools/spec-lint.ts',
    'Do:     Check the sample.',
    'Check:  npm run test:one -- "spec-lint: accepts"',
    'Expect: 1 pass, 0 fail',
    'If stuck: Open the template.',
  ].join('\n')).join('\n\n');
  return `# ${phase} Sample phase: tasks\n\n${checklist}\n\n${cards}`;
}

test('spec-lint: accepts a good file', () => {
  assert.deepEqual(lint(phase, sample()), []);
  const extended = sample(26)
    .replace('- [ ] P010.01 [SOL] [T1] Sample pocket', '- [x] P010.01 [SOL] [T1] Sample pocket (repaired)')
    .replace('### P010.01  Sample pocket   [SOL] [T1]', '### P010.01  Sample pocket   [SOL] [T1] (repaired)');
  const converged = `Converged 2026-01-01\n\n${extended}\n\n## Evidence\nThe phase checks passed.`;
  assert.deepEqual(lint(phase, converged), []);
});
