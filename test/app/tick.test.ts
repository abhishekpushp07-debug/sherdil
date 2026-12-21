import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import { tick } from '../../tools/tick.ts';

test('tick: ticks one pocket', () => {
  const before = [
    '# P002 tasks',
    '- [x] P002.01 Finished pocket',
    '- [ ] P002.020 A longer number',
    '- [ ] P002.02 Target pocket',
    '- [ ] P002.03 Another pocket',
    '',
    '### P002.02 Target pocket',
    'Do: Keep the description unchanged.',
    '',
  ].join('\r\n');

  assert.deepEqual(tick(before, 'P002.02'), {
    ok: true,
    text: before.replace('- [ ] P002.02 Target pocket', '- [x] P002.02 Target pocket'),
  });
  assert.deepEqual(tick(before, 'P002.01'), { ok: false, reason: 'Pocket P002.01 is already ticked' });
  assert.deepEqual(tick(before, 'P002.09'), { ok: false, reason: 'Unknown pocket P002.09' });
});

test('tick: refuses when previous is unticked', () => {
  const gap = [
    '- [ ] P002.01 First',
    '- [ ] P002.02 Second',
    '- [x] P002.03 Third',
    '- [ ] P002.04 Fourth',
  ].join('\n');
  assert.deepEqual(tick(gap, 'P002.04'), { ok: false, reason: 'Pocket P002.01 must be ticked first' });
  assert.deepEqual(tick(gap, 'P002.01'), { ok: true, text: gap.replace('- [ ] P002.01', '- [x] P002.01') });

  const afterGate = '- [x] P002.01 First\n- [x] P002.25 Gate\n- [ ] P002.26 Follow-up\n';
  assert.deepEqual(tick(afterGate, 'P002.26'), { ok: true, text: afterGate.replace('- [ ]', '- [x]') });
});

test('tick: command ticks a copy', (t) => {
  const specs = mkdtempSync(join(tmpdir(), 'pocket-tick-'));
  t.after(() => rmSync(specs, { recursive: true, force: true }));
  const phase = join(specs, 'P002');
  mkdirSync(phase);
  const tasks = join(phase, 'tasks.md');
  const before = '- [ ] P002.01\tFirst\n- [ ] P002.02 Second\n';
  writeFileSync(tasks, before);

  const script = fileURLToPath(new URL('../../tools/tick.ts', import.meta.url));
  const run = (id: string) => spawnSync(process.execPath, [script, id, specs], { encoding: 'utf8' });
  const good = run('P002.01');
  assert.equal(good.status, 0, good.stderr);
  const after = before.replace('- [ ] P002.01', '- [x] P002.01');
  assert.equal(readFileSync(tasks, 'utf8'), after);

  const unknown = run('P002.09');
  assert.equal(unknown.status, 1, unknown.stderr);
  assert.equal(unknown.stderr.trim(), 'Unknown pocket P002.09');
  assert.equal(readFileSync(tasks, 'utf8'), after);
});
