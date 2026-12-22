import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

export function nextPocket(text: string): string | undefined {
  const id = /^- \[ \] (S\d{3}\.\d{2})(?=\s|$)/m.exec(text)?.[1];
  if (!id) return undefined;

  const headings = [...text.matchAll(/^#{1,6}[ \t]+.*$/gm)];
  const block = headings.findIndex(([heading]) => /^###[ \t]+(S\d{3}\.\d{2})(?=\s|$)/.exec(heading)?.[1] === id);
  if (block < 0) return undefined;
  return text.slice(headings[block]!.index, headings[block + 1]?.index).trimEnd();
}

export function nextInSpecs(phase?: string, root = 'specs'): string {
  const phases = readdirSync(root, { withFileTypes: true })
    .filter((entry) => entry.isDirectory() && /^S\d{3}$/.test(entry.name) && entry.name >= 'S001' && entry.name <= 'S100')
    .map((entry) => entry.name)
    .sort();

  for (const name of phases) {
    if (phase !== undefined && name !== phase) continue;
    const tasks = readFileSync(join(root, name, 'tasks.md'), 'utf8');
    if (tasks.startsWith('Converged')) continue;
    const block = nextPocket(tasks);
    if (block !== undefined) return block;
  }
  return 'all phases done';
}

if (import.meta.main) console.log(nextInSpecs(process.argv[2]));
