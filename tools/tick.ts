import { mkdtempSync, readFileSync, renameSync, rmSync, statSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

type TickResult = { ok: true; text: string } | { ok: false; reason: string };

export function tick(text: string, id: string): TickResult {
  const rows = [...text.matchAll(/^- \[([ xX])\] (S\d{3}\.\d{2})(?=\s|$)/gm)];
  const target = rows.find((row) => row[2] === id);
  if (!target) return { ok: false, reason: `Unknown pocket ${id}` };
  if (target[1] !== ' ') return { ok: false, reason: `Pocket ${id} is already ticked` };
  const previous = rows.find((row) => row.index < target.index && row[1] === ' ');
  if (previous) return { ok: false, reason: `Pocket ${previous[2]} must be ticked first` };

  const box = target.index + '- ['.length;
  return { ok: true, text: `${text.slice(0, box)}x${text.slice(box + 1)}` };
}

function writeTasks(file: string, text: string): void {
  const folder = mkdtempSync(join(dirname(file), '.tick-'));
  const staged = join(folder, 'tasks.md');
  try {
    writeFileSync(staged, text, { mode: statSync(file).mode & 0o777 });
    renameSync(staged, file);
  } finally {
    rmSync(folder, { recursive: true, force: true });
  }
}

function refuse(reason: string): void {
  console.error(reason);
  process.exitCode = 1;
}

function main(): void {
  const [, , id, specs = 'specs'] = process.argv;
  if (!id || !/^S\d{3}\.\d{2}$/.test(id)) {
    refuse('Use node tools/tick.ts S000.00 [specs folder]');
    return;
  }

  const tasks = join(specs, id.slice(0, 4), 'tasks.md');
  try {
    const result = tick(readFileSync(tasks, 'utf8'), id);
    if (result.ok) writeTasks(tasks, result.text);
    else refuse(result.reason);
  } catch (error) {
    refuse(`Could not tick ${id}: ${error instanceof Error ? error.message : String(error)}`);
  }
}

if (process.argv[1] === fileURLToPath(import.meta.url)) main();
