import { existsSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

export function report(tasksText: string, blockedText: string) {
  const done: string[] = [];
  const open: string[] = [];
  const blocked: string[] = [];
  const blockedIds = new Set(blockedText.match(/\bS\d{3}\.\d{2}\b/g) ?? []);

  for (const [, mark, id] of tasksText.matchAll(/^- \[([ xX])\] (S\d{3}\.\d{2})(?=\s|$)/gm)) {
    if (!id) continue;
    if (mark !== ' ') done.push(id);
    else if (blockedIds.has(id)) blocked.push(id);
    else open.push(id);
  }

  const doneIds = new Set(done);
  const checks = new Map<string, number>();
  for (const block of tasksText.split(/(?=^#{1,6}[ \t])/m)) {
    const id = /^###[ \t]+(S\d{3}\.\d{2})(?=\s|$)/.exec(block)?.[1];
    if (!id || !doneIds.has(id)) continue;
    const command = /^Check:[ \t]*(.*)$/m.exec(block)?.[1]?.trim();
    if (!command) continue;
    const name = /^(LOOK|YOU)\b/.exec(command)?.[1] ?? command;
    checks.set(name, (checks.get(name) ?? 0) + 1);
  }
  return { done, open, blocked, checks: Object.fromEntries(checks) };
}

function main(phase?: string): void {
  if (!phase || !/^S\d{3}$/.test(phase)) {
    console.error('Usage: node tools/phase-report.ts S001');
    process.exitCode = 1;
    return;
  }

  const tasks = readFileSync(join('specs', phase, 'tasks.md'), 'utf8');
  const blockedPath = join('specs', phase, 'BLOCKED.md');
  const notes = existsSync(blockedPath) ? readFileSync(blockedPath, 'utf8') : '';
  const { done, open, blocked, checks } = report(tasks, notes);
  for (const [label, ids] of [['Done', done], ['Open', open], ['Blocked', blocked]] as const) {
    console.log(`${label} (${ids.length})`, ...ids);
  }
  console.log('Checks');
  for (const [command, count] of Object.entries(checks)) console.log(`  ${count} × ${command}`);
}

if (import.meta.main) main(process.argv[2]);
