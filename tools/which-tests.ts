import { execFileSync } from 'node:child_process';
import { existsSync } from 'node:fs';
import { relative, sep } from 'node:path';

function changedFiles(): string[] {
  const explicit = process.argv.slice(2);
  if (explicit.length > 0) return explicit.map((file) => relative(process.cwd(), file).split(sep).join('/'));

  return execFileSync('git', ['status', '--porcelain=v1', '-z', '--no-renames', '--untracked-files=all'], {
    encoding: 'utf8',
  }).split('\0').filter(Boolean).map((entry) => entry.slice(3));
}

function appSuite(file: string): string | null {
  const path = file.replace(/^src\/(?:app|platform)\/([\w./-]+)\.ts$/, 'test/app/$1.test.ts');
  return /^test\/app\/[\w./-]+\.test\.ts$/.test(path) && existsSync(path) ? path : null;
}

const changed = changedFiles();
const has = (pattern: RegExp): boolean => changed.some((file) => pattern.test(file));
const checks: string[] = [];
if (has(/\.ts$/)) checks.push('npm run typecheck');
if (has(/^src\/core\//)) checks.push('npm test', 'npm run test:golden');
else if (has(/^test\/core/)) checks.push('npm test');
if (has(/^src\/core\/data\/missions/)) checks.push('npm run sim -- all 10');

const appSuites = new Set(changed.filter((file) => /^(src\/(app|platform)|test\/app)\//.test(file)).map(appSuite));
if (appSuites.has(null)) checks.push('npm run test:app');
else for (const suite of appSuites) checks.push(`node --test ${suite}`);

if (has(/^src\/(app|platform|render|web)\/|^tools\/build\.ts$/)) checks.push('npm run build');
if (has(/^server\//)) checks.push('npm run test:server');
if (has(/^(tools\/which-tests|test\/tools\/which-tests\.test)\.ts$/)) checks.push('node --test test/tools/which-tests.test.ts');
console.log(checks.length > 0 ? checks.join('\n') : 'No checks matched the selected files.');
