// npm run which  -> prints the cheapest set of checks that covers the files you changed.
// Rule: never run more than this prints. Never run less.
import { execSync } from 'node:child_process';

const changed = (process.argv.slice(2).length > 0 ? process.argv.slice(2) : execSync('git diff --name-only HEAD', { encoding: 'utf8' }).split('\n')).filter(Boolean);
const any = (re: RegExp): boolean => changed.some((f) => re.test(f));
const out: string[] = [];
if (any(/\.ts$/)) out.push('npm run typecheck            # 2 s, every time a .ts file changes');
if (any(/^src\/core\//)) out.push('npm test                     # 1 s, the rules changed', 'npm run test:golden          # 10 s, the rules changed: replays all 20 missions');
else if (any(/^test\/core/)) out.push('npm test                     # 1 s');
if (any(/^src\/core\/data\/missions/)) out.push('npm run sim -- all 10        # 90 s, mission numbers changed: bot must still win every mission');
if (any(/^src\/(render|web)\//)) out.push('npm run build                # 1 s, then open out/sher-choti.html once');
if (any(/^server\//)) out.push('npm run test:server          # the database tests');
console.log(out.length > 0 ? out.join('\n') : 'Nothing to run: no code changed.');
