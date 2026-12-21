import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

export function nextPocket(text: string): string | undefined {
  const id = /^- \[ \] (P\d{3}\.\d{2})(?=\s|$)/m.exec(text)?.[1];
  if (!id) return undefined;

  const headings = [...text.matchAll(/^#{1,6}[ \t]+.*$/gm)];
  const block = headings.findIndex(([heading]) => /^###[ \t]+(P\d{3}\.\d{2})(?=\s|$)/.exec(heading)?.[1] === id);
  if (block < 0) return undefined;
  return text.slice(headings[block]!.index, headings[block + 1]?.index).trimEnd();
}

function nextInSpecs(phase?: string): string {
  const phases = readdirSync('specs', { withFileTypes: true })
    .filter((entry) => entry.isDirectory() && /^P\d{3}$/.test(entry.name))
    .map((entry) => entry.name)
    .sort();

  for (const name of phases) {
    if (phase !== undefined && name !== phase) continue;
    const tasks = readFileSync(join('specs', name, 'tasks.md'), 'utf8');
    if (tasks.startsWith('Converged')) continue;
    const block = nextPocket(tasks);
    if (block !== undefined) return block;
  }
  return 'all phases done';
}

if (import.meta.main) console.log(nextInSpecs(process.argv[2]));
