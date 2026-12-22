// Explicit paths select focused checks. With no paths, include all work in the current phase.
// --run executes that whole list (explicit paths are additive) and checks the canonical task file.
import { execFileSync, spawnSync } from 'node:child_process';
import { existsSync, readFileSync } from 'node:fs';
import { join, relative, sep } from 'node:path';
import { pathToFileURL } from 'node:url';

function git(args: string[], input?: string): string {
  return execFileSync('git', args, { input, encoding: 'utf8', maxBuffer: 32 * 1024 * 1024 });
}

function workingFiles(): string[] {
  return git(['status', '--porcelain=v1', '-z', '--no-renames', '--untracked-files=all'])
    .split('\0').filter(Boolean).map(entry => entry.slice(3));
}

function phaseHistory(files: string[]): string | undefined {
  const dirty = files.flatMap(file => /^specs\/(S\d{3})\/tasks\.md$/.exec(file)?.[1] ?? []);
  if (dirty.length > 1) return;
  const head = spawnSync('git', ['rev-parse', '--verify', '--quiet', 'HEAD'], { encoding: 'utf8' });
  if (head.status === 1) return dirty[0]; // An unborn branch still has working files.
  if (head.status !== 0) throw new Error('Could not identify the current commit.');
  const subject = git(['log', '-1', '--format=%s']);
  const phase = dirty.length === 1 ? dirty[0] : /^(S\d{3})\.\d{2}: /.exec(subject)?.[1];
  if (!phase) return;

  // Provisional work reused the pocket IDs. Only first-parent commits updating the
  // matching canonical checklist count. Read their complete diffs in a single batch.
  const log = git(['log', '--first-parent', '--format=%H %P%x09%s', '--grep=^' + phase + '[.]',
    '--', `specs/${phase}/tasks.md`]);
  const commits: string[] = [];
  for (const line of log.split('\n')) {
    const [ids, title] = line.split('\t');
    if (!ids || !title || /^(S\d{3})\.\d{2}: /.exec(title)?.[1] !== phase) continue;
    commits.push(ids.trim().split(' ').slice(0, 2).join(' ')); // First parent even on merge commits.
  }
  if (!dirty.length && commits[0]?.split(' ')[0] !== head.stdout.trim()) return;
  if (commits.length) {
    const paths = git(['diff-tree', '--stdin', '--root', '--no-renames', '--no-commit-id', '-r', '-z', '--name-only'],
      commits.join('\n') + '\n');
    for (const path of paths.split('\0')) if (path) files.push(path);
  }
  return phase;
}

function appSuite(file: string): string | null {
  const path = file.replace(/^src\/(?:app|platform)\/([\w./-]+)\.ts$/, 'test/app/$1.test.ts');
  return /^test\/app\/[\w./-]+\.test\.ts$/.test(path) && existsSync(path) ? path : null;
}

export function checksFor(files: readonly string[], phaseWide = false): string[] {
  const has = (pattern: RegExp): boolean => files.some(file => pattern.test(file));
  const checks: string[] = [];
  if (has(/^src\/.*\.ts$/)) checks.push('npm run check');
  else if (has(/\.ts$/)) checks.push('npm run typecheck');
  if (phaseWide || has(/^(src\/(core|audio)\/|test\/core[./]|test\/rules\/|design\/)/)) checks.push('npm test');
  if (has(/^src\/core\/|^test\/golden[./]/)) checks.push('npm run test:golden');
  if (has(/^src\/core\/data\/missions/)) checks.push('npm run sim -- all 10');

  if (has(/^(src|test)\/core2\//)) checks.push('node --test test/core2/**/*.test.ts');
  if (has(/^src\/core2\/|^test\/golden2\.(json|test\.ts)$/)) checks.push('npm run golden2');
  if (has(/^(src\/(app2|render\/field2|film)|test\/app2)\//)) checks.push('node --test test/app2/**/*.test.ts');
  if (has(/^design2\//)) checks.push('npm run validate2');

  const suites = new Set(files.filter(file => /^(src\/(app|platform)|test\/app)\//.test(file)).map(appSuite));
  if (suites.has(null)) checks.push('npm run test:app');
  else for (const suite of suites) {
    // npm test includes top-level app suites on the merged branch. Nested suites still need a direct run.
    if (phaseWide && suite && /^test\/app\/[^/]+$/.test(suite)) continue;
    checks.push(`node --test ${suite}`);
  }

  if (has(/^src\/(app|app2|platform|render|film|web|audio)\/|^tools\/build\.ts$|^art\/valley\//)) checks.push('npm run build');
  if (has(/^server\//)) checks.push('npm run test:server');
  if (has(/^(tools\/which-tests|test\/tools\/which-tests\.test)\.ts$/)) checks.push('node --test test/tools/which-tests.test.ts');
  if (has(/^(src\/core\/data\/|design\/|docs\/DENY_WORDS\.txt$)/)) checks.push('npm run validate');
  return checks;
}

function fail(reason: string): never {
  console.error(`GATE FAILED: ${reason}`);
  process.exit(1);
}

export function taskProblem(phase: string, root = '.'): string | undefined {
  if (!/^S\d{3}$/.test(phase) || phase < 'S001' || phase > 'S100') return `Invalid phase ${phase}`;
  const tasks = `specs/${phase}/tasks.md`;
  const file = join(root, tasks);
  if (!existsSync(file)) return `Missing ${tasks}`;
  const lines = readFileSync(file, 'utf8').split(/\r?\n/);
  const open = lines.filter(line => {
    const item = /^\s*-\s+\[ \]\s*(\S*)/.exec(line);
    return item && item[1] !== `${phase}.25`;
  });
  if (open.length) return `${open.length} unticked line(s) in ${tasks}, first: ${open[0]}`;
  if (!/^Converged\b/.test(lines[0] ?? '')) return `${tasks} does not start with Converged`;
  return undefined;
}

function gate(checks: string[], phase: string | undefined) {
  if (!phase) fail('No active canonical phase.');
  let done = 0;
  for (const command of checks) {
    console.log(`\nGATE > ${command}`);
    const [program, ...args] = command.split(' ');
    const result = spawnSync(program === 'node' ? process.execPath : program!, args, { stdio: 'inherit' });
    if (result.status !== 0) fail(`${command} (${done} of ${checks.length} passed)`);
    done++;
  }
  const problem = taskProblem(phase);
  if (problem) fail(problem);
  console.log(`\nGATE PASSED: ${done} of ${checks.length} checks`);
}

function main(args: string[]) {
  const run = args.includes('--run');
  const files = args.filter(arg => arg !== '--run').map(file => relative(process.cwd(), file).split(sep).join('/'));
  let phase: string | undefined;
  if (run || !files.length) {
    const working = workingFiles();
    phase = phaseHistory(working);
    files.push(...working);
  }
  const checks = checksFor(files, !!phase);
  console.log(checks.length ? checks.join('\n') : 'No checks matched the selected files.');
  if (run) gate(checks, phase);
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) main(process.argv.slice(2));
