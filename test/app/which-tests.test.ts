import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';
import { checksFor, taskProblem } from '../../tools/which-tests.ts';

test('which-tests: three sample diffs', () => {
  assert.deepEqual(checksFor(['src/core/sim.ts']), ['npm run check', 'npm test', 'npm run test:golden']);
  assert.deepEqual(checksFor(['src/web/main.ts']), ['npm run check', 'npm run build']);
  assert.deepEqual(checksFor(['server/test.ts']), ['npm run typecheck', 'npm run test:server']);
});

test('which-tests: sees untracked files', t => {
  const cwd = mkdtempSync(join(tmpdir(), 'sherdil-untracked-'));
  t.after(() => rmSync(cwd, { recursive: true, force: true }));
  execFileSync('git', ['init', '-q'], { cwd });
  mkdirSync(join(cwd, 'src/core'), { recursive: true });
  mkdirSync(join(cwd, 'server'));
  writeFileSync(join(cwd, '.git/info/exclude'), 'server/ignored.ts\n');
  writeFileSync(join(cwd, 'server/ignored.ts'), '');
  writeFileSync(join(cwd, 'src/core/sim.ts'), '');

  const untracked = execFileSync('git', ['ls-files', '--others', '--exclude-standard', '-z'], { cwd, encoding: 'utf8' });
  assert.equal(untracked, 'src/core/sim.ts\0');
  const tool = fileURLToPath(new URL('../../tools/which-tests.ts', import.meta.url));
  const output = execFileSync(process.execPath, [tool], { cwd, encoding: 'utf8' });
  assert.deepEqual(output.trim().split('\n'), ['npm run check', 'npm test', 'npm run test:golden']);
});

test('which-tests: source change asks for check', () => {
  const commands = checksFor(['src/app/save.ts']);
  assert.deepEqual(commands, ['npm run check', 'node --test test/app/save.test.ts', 'npm run build']);
});

test('plan2: gate reads the S task file', t => {
  const root = mkdtempSync(join(tmpdir(), 'sherdil-gate-'));
  t.after(() => rmSync(root, { recursive: true, force: true }));
  const folder = join(root, 'specs', 'S003');
  mkdirSync(folder, { recursive: true });
  const tasks = join(folder, 'tasks.md');
  assert.match(taskProblem('S003', root)!, /Missing specs\/S003\/tasks.md/);
  const open = 'Converged 2026-12-22\n- [ ] S003.02 Second\n- [ ] S003.25 Gate\n';
  writeFileSync(tasks, open);
  assert.match(taskProblem('S003', root)!, /specs\/S003\/tasks\.md.*S003\.02/);
  const ready = open.replace('[ ]', '[x]');
  writeFileSync(tasks, ready);
  assert.equal(taskProblem('S003', root), undefined);
  writeFileSync(tasks, ready.replace('Converged', 'Proposed'));
  assert.match(taskProblem('S003', root)!, /Converged/);
  assert.match(taskProblem('P003', root)!, /Invalid/);
});
