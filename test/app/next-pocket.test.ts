import assert from 'node:assert/strict';
import { test } from 'node:test';
import { mkdtempSync, mkdirSync, writeFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { nextPocket, nextInSpecs } from '../../tools/next-pocket.ts';

test('next-pocket: returns first unticked block', () => {
  const middle = '### S010.02  Second pocket   [SOL] [T1]\nGoal:   Verify the parser.';
  const last = '### S010.03  Third pocket   [SOL] [T0]\nGoal:   Verify the command.';
  const text = [
    '# S010 Test phase: tasks',
    '- [x] S010.01 [SOL] [T5] First pocket\n- [ ] S010.02 [SOL] [T1] Second pocket\n- [ ] S010.03 [SOL] [T0] Third pocket',
    '### S010.01  First pocket   [SOL] [T5]\nGoal:   Establish a sample.',
    middle,
    last,
  ].join('\n\n');

  assert.equal(nextPocket(text), middle);
  const onlyLast = text.replace('- [ ] S010.02', '- [x] S010.02');
  assert.equal(nextPocket(onlyLast), last);
  assert.equal(nextPocket(onlyLast.replace('- [ ] S010.03', '- [x] S010.03')), undefined);
});

test('plan2: next pocket comes from S phases', t => {
  const root = mkdtempSync(join(tmpdir(), 'sherdil-next-'));
  t.after(() => rmSync(root, { recursive: true, force: true }));
  for (const phase of ['P052', 'S000', 'S001', 'S002', 'S100', 'S101']) {
    mkdirSync(join(root, phase));
    const intro = phase === 'S001' ? 'Converged\n' : '';
    writeFileSync(join(root, phase, 'tasks.md'),
      intro + '- [ ] ' + phase + '.01\n### ' + phase + '.01  First\nGoal: check.\n');
  }
  assert.equal(nextInSpecs(undefined, root), '### S002.01  First\nGoal: check.');
  assert.equal(nextInSpecs('S100', root), '### S100.01  First\nGoal: check.');
  for (const phase of ['P052', 'S000', 'S101', 'S001']) {
    assert.equal(nextInSpecs(phase, root), 'all phases done');
  }
  assert.equal(nextPocket('- [ ] P052.01\n### P052.01  Old'), undefined);
});
