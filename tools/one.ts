// npm run test:one -- "<start of a test name>"  -> runs only the tests whose name matches. The cheapest real check.
import { spawnSync } from 'node:child_process';
import { existsSync, globSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

/** Test files whose text holds the name: only these are started, so one test costs one file. */
export function filesFor(name: string): string[] {
  const all = ['test/core.test.ts', 'test/golden.test.ts', ...globSync('test/rules/*.test.ts'), ...globSync('test/app/*.test.ts'), ...globSync('test/slow/*.test.ts')];
  return all.filter((f) => existsSync(f) && readFileSync(f, 'utf8').includes(name));
}

function main(): void {
  const pattern = process.argv.slice(2).join(' ');
  if (!pattern) { console.error('usage: npm run test:one -- "<start of a test name>"'); process.exit(2); }
  const files = filesFor(pattern);
  if (files.length === 0) { console.error(`No test name matches "${pattern}". Nothing was tested.`); process.exit(1); }
  const r = spawnSync(process.execPath, ['--test', '--test-name-pattern', pattern, ...files], { encoding: 'utf8' });
  // A file with no matching test is still reported by Node as "ok N - <file>". Those lines are not tests: drop them,
  // or a mistyped name would look like a pass.
  const lines = r.stdout.split('\n').filter((l) => /^(ok|not ok) /.test(l) && !/# SKIP/.test(l) && !/\.test\.ts\s*$/.test(l));
  const failed = lines.filter((l) => l.startsWith('not ok')).length;
  console.log([...lines, `# pass ${lines.length - failed}`, `# fail ${failed}`].join('\n'));
  if (lines.length === 0) { console.error(`No test name matches "${pattern}". Nothing was tested.`); process.exit(1); }
  process.exit(failed > 0 || (r.status ?? 1) !== 0 ? 1 : 0);
}

if (process.argv[1] === fileURLToPath(import.meta.url)) main();
