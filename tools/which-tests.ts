// npm run which  -> prints the cheapest set of checks that covers the files you changed.
// With no arguments it looks at uncommitted changes plus every commit of the phase you are in
// (commits are named "P014.07: ..."), so at a phase gate it covers the whole phase.
// Rule: never run more than this prints. Never run less.
// npm run gate   -> the same list, but it RUNS each command in order and stops at the first failure. Phase gates use this.
import { execSync, spawnSync } from 'node:child_process';
import { existsSync, readFileSync } from 'node:fs';

const git = (cmd: string): string[] => { try { return execSync(`git ${cmd}`, { encoding: 'utf8' }).split('\n').filter(Boolean); } catch { return []; } };
const phase = /^(P\d{3})\./.exec(git('log -1 --pretty=%s')[0] ?? '')?.[1];
function changedFiles(): string[] {
  const named = process.argv.slice(2).filter((a) => a !== '--run');
  if (named.length > 0) return named;
  const files = new Set(git('diff --name-only HEAD'));
  if (phase) for (const f of git(`log --name-only --pretty=format: --grep=^${phase}\\.`)) files.add(f);
  return [...files];
}
const changed = changedFiles();
const any = (re: RegExp): boolean => changed.some((f) => re.test(f));
const out: string[] = [];
if (any(/\.ts$/)) out.push('npm run typecheck            # 2 s, a .ts file changed');
if (any(/^(src\/(core|app|audio|platform)|test|design)\//)) out.push('npm test                     # 4 s, rules, app code, tests or design tables changed');
if (any(/^src\/core\//)) out.push('npm run test:golden          # 10 s, the rules changed: replays all 20 missions');
if (any(/^src\/core\/data\/missions/)) out.push('npm run sim -- all 10        # 90 s, mission numbers changed: the bot must still win every mission');
if (any(/^src\/(render|web|app|audio)\//)) out.push('npm run build                # 1 s, then open out/sher-choti.html once');
if (any(/^server\//)) out.push('npm run test:server          # 3 s, the database changed');
console.log(out.length > 0 ? out.join('\n') : 'Nothing to run: no code, table or test changed.');
if (process.argv.includes('--run')) {
  let done = 0;
  for (const line of out) {
    const cmd = line.split('#')[0]!.trim();
    console.log(`\nGATE > ${cmd}`);
    const r = spawnSync(cmd, { shell: true, stdio: 'inherit' });
    if (r.status !== 0) { console.error(`GATE FAILED at: ${cmd} (${done} of ${out.length} passed)`); process.exit(1); }
    done += 1;
  }
  // The phase is closed only when its task file says so: nothing unticked but the gate itself, and Converged on line 1.
  const tasks = phase ? `specs/${phase}/tasks.md` : '';
  if (tasks && existsSync(tasks)) {
    const lines = readFileSync(tasks, 'utf8').split('\n');
    const open = lines.filter((l) => /^- \[ \] /.test(l) && !l.includes(`${phase}.25 `));
    if (open.length > 0) { console.error(`GATE FAILED: ${open.length} unticked line(s) in ${tasks}, first: ${open[0]}`); process.exit(1); }
    if (!(lines[0] ?? '').startsWith('Converged')) { console.error(`GATE FAILED: ${tasks} does not start with Converged`); process.exit(1); }
  }
  console.log(`\nGATE PASSED: ${done} of ${out.length} checks`);
}

