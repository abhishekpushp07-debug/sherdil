// npm run test:one -- "<start of a test name>"  -> runs only the tests whose name matches. The cheapest real check.
import { spawnSync } from 'node:child_process';
import { existsSync, globSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

/** Test files whose text holds the name: only these are started, so one test costs one file. */
export function filesFor(name: string, root = '.'): string[] {
  const all = ['test/core.test.ts', 'test/golden.test.ts', 'test/golden2.test.ts',
    ...globSync('test/{rules,app,slow,core2,app2}/**/*.test.ts', { cwd: root })];
  return all.filter((f) => existsSync(join(root, f)) && readFileSync(join(root, f), 'utf8').includes(name));
}

function main(): void {
  const pattern = process.argv.slice(2).join(' ');
  if (!pattern) { console.error('usage: npm run test:one -- "<start of a test name>"'); process.exit(2); }
  const files = filesFor(pattern);
  if (files.length === 0) { console.error(`No test name matches "${pattern}". Nothing was tested.`); process.exit(1); }
  const literal = pattern.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const r = spawnSync(process.execPath, ['--test', '--test-reporter=tap', '--test-name-pattern', literal, ...files], { encoding: 'utf8' });
  // Ignore file-only successes and suite totals (immediately after the child test plan).
  const lines = r.stdout.split('\n').filter((line, i, report) =>
    /^\s*(not )?ok \d+ - /.test(line) && !/# (SKIP|TODO)\b/.test(line) && !/\.test\.ts\s*$/.test(line)
    && !/^\s*1\.\.\d+\s*$/.test(report[i - 1] ?? ''));
  const failed = lines.filter((l) => l.trimStart().startsWith('not ok')).length;
  console.log([...lines, `# pass ${lines.length - failed}`, `# fail ${failed}`].join('\n'));
  if (lines.length === 0) { console.error(`No test name matches "${pattern}". Nothing was tested.`); process.exit(1); }
  process.exit(failed > 0 || (r.status ?? 1) !== 0 ? 1 : 0);
}

if (process.argv[1] === fileURLToPath(import.meta.url)) main();
