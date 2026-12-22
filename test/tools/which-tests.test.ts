import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';

const tool = fileURLToPath(new URL('../../tools/which-tests.ts', import.meta.url));
const project = fileURLToPath(new URL('../..', import.meta.url));

function checks(cwd: string, ...files: string[]): string[] {
  return execFileSync(process.execPath, [tool, ...files], { cwd, encoding: 'utf8' }).trim().split('\n');
}

test('explicit app paths select only the relevant suites and deduplicate them', () => {
  assert.deepEqual(checks(project, './src/app/save.ts', 'src/platform/storage.ts', 'test/app/controls.test.ts', 'test/app/save.test.ts'), [
    'npm run check',
    'node --test test/app/save.test.ts',
    'node --test test/app/storage.test.ts',
    'node --test test/app/controls.test.ts',
    'npm run build',
  ]);
  assert.deepEqual(checks(project, 'src/app/future.ts'), ['npm run check', 'npm run test:app', 'npm run build']);
});

test('without arguments, staged, unstaged and non-ignored untracked files select checks', (t) => {
  const cwd = mkdtempSync(join(tmpdir(), 'sherdil-which-'));
  t.after(() => rmSync(cwd, { recursive: true, force: true }));

  const git = (...args: string[]): void => {
    execFileSync('git', ['-c', 'core.hooksPath=.git/fixture-hooks', '-c', 'commit.gpgSign=false', ...args], { cwd, stdio: 'ignore' });
  };
  const write = (file: string, contents: string): void => {
    const path = join(cwd, file);
    mkdirSync(dirname(path), { recursive: true });
    writeFileSync(path, contents);
  };

  git('init', '-q');
  write('.gitignore', 'server/ignored.ts\n');
  write('test/core.test.ts', '');
  write('test/app/storage.test.ts', '');
  git('add', '.');
  git('-c', 'user.name=Test', '-c', 'user.email=test@example.invalid', 'commit', '-qm', 'Initial fixture');
  assert.deepEqual(checks(cwd), ['No checks matched the selected files.']);

  write('test/core.test.ts', '\n');
  write('server/ignored.ts', '');
  assert.deepEqual(checks(cwd), ['npm run typecheck', 'npm test']);

  write('src/core/data/missions.ts', '');
  git('add', 'src/core/data/missions.ts');
  write('src/platform/storage.ts', '');
  assert.deepEqual(checks(cwd), [
    'npm run check', 'npm test', 'npm run test:golden', 'npm run sim -- all 10',
    'node --test test/app/storage.test.ts', 'npm run build', 'npm run validate',
  ]);
  assert.deepEqual(checks(cwd, 'test/core.test.ts'), ['npm run typecheck', 'npm test']);
});
