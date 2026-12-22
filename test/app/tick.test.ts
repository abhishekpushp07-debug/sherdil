import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import { report } from '../../tools/phase-report.ts';
import { tick } from '../../tools/tick.ts';

test('tick: ticks one pocket', () => {
  const before = [
    '# S002 tasks',
    '- [x] S002.01 Finished pocket',
    '- [ ] S002.020 A longer number',
    '- [ ] S002.02 Target pocket',
    '- [ ] S002.03 Another pocket',
    '',
    '### S002.02 Target pocket',
    'Do: Keep the description unchanged.',
    '',
  ].join('\r\n');

  assert.deepEqual(tick(before, 'S002.02'), {
    ok: true,
    text: before.replace('- [ ] S002.02 Target pocket', '- [x] S002.02 Target pocket'),
  });
  assert.deepEqual(tick(before, 'S002.01'), { ok: false, reason: 'Pocket S002.01 is already ticked' });
  assert.deepEqual(tick(before, 'S002.09'), { ok: false, reason: 'Unknown pocket S002.09' });
});

test('tick: refuses when previous is unticked', () => {
  const gap = [
    '- [ ] S002.01 First',
    '- [ ] S002.02 Second',
    '- [x] S002.03 Third',
    '- [ ] S002.04 Fourth',
  ].join('\n');
  assert.deepEqual(tick(gap, 'S002.04'), { ok: false, reason: 'Pocket S002.01 must be ticked first' });
  assert.deepEqual(tick(gap, 'S002.01'), { ok: true, text: gap.replace('- [ ] S002.01', '- [x] S002.01') });

  const afterGate = '- [x] S002.01 First\n- [x] S002.25 Gate\n- [ ] S002.26 Follow-up\n';
  assert.deepEqual(tick(afterGate, 'S002.26'), { ok: true, text: afterGate.replace('- [ ]', '- [x]') });
});

test('plan2: tick marks an S pocket on a copy', (t) => {
  const specs = mkdtempSync(join(tmpdir(), 'pocket-tick-'));
  t.after(() => rmSync(specs, { recursive: true, force: true }));
  const phase = join(specs, 'S002');
  mkdirSync(phase);
  const tasks = join(phase, 'tasks.md');
  const before = '- [ ] S002.01\tFirst\n- [ ] S002.02 Second\n';
  writeFileSync(tasks, before);

  const script = fileURLToPath(new URL('../../tools/tick.ts', import.meta.url));
  const run = (id: string) => spawnSync(process.execPath, [script, id, specs], { encoding: 'utf8' });
  assert.equal(run('S002.02').status, 1);
  assert.equal(readFileSync(tasks, 'utf8'), before);
  const good = run('S002.01');
  assert.equal(good.status, 0, good.stderr);
  const after = before.replace('- [ ] S002.01', '- [x] S002.01');
  assert.equal(readFileSync(tasks, 'utf8'), after);

  assert.deepEqual(report(readFileSync(tasks, 'utf8'), ''), {
    done: ['S002.01'], open: ['S002.02'], blocked: [], checks: {},
  });
  assert.equal(run('P002.01').status, 1);
  const unknown = run('S002.09');
  assert.equal(unknown.status, 1, unknown.stderr);
  assert.equal(unknown.stderr.trim(), 'Unknown pocket S002.09');
  assert.equal(readFileSync(tasks, 'utf8'), after);
});
