import { existsSync, mkdtempSync, readFileSync, renameSync, rmSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { MISSIONS } from '../src/core/data/missions.ts';
import { diffRows, formatTable, fromJson, parseArgs, runRow, toJson, type Row } from './sweep-lib.ts';

const baselinePath = new URL('./sweep-last.json', import.meta.url);

function readTable(): Row[] | undefined {
  if (!existsSync(baselinePath)) return undefined;
  const saved = fromJson(readFileSync(baselinePath, 'utf8'));
  if (saved.kind === 'bad') throw new Error(`Could not read sweep-last.json: ${saved.reason}`);
  return saved.rows;
}

function signed(value: number, suffix = ''): string {
  return `${value > 0 ? '+' : ''}${value}${suffix}`;
}

function printTable(rows: readonly Row[], oldRows: readonly Row[] | undefined): void {
  const [heading, ...lines] = formatTable(rows).split('\n');
  if (!oldRows) {
    console.log([heading, ...lines].join('\n'));
    return;
  }
  console.log(heading + '   Δ Wins    Δ Time    Δ Pace');
  function percent(value: number | null) {
    return value === null ? 'new' : signed(Number(value.toFixed(2)), '%');
  }
  for (const [index, diff] of diffRows(oldRows, rows).entries()) {
    const line = lines[index]!;
    if (diff.kind === 'new') console.log(line + '      new');
    else if (diff.before.seeds !== diff.after.seeds) console.log(line + '      different seed count');
    else console.log(line, signed(diff.wins).padStart(8), percent(diff.secondsPercent).padStart(9),
      percent(diff.pacePercent).padStart(9));
  }
}

function saveTable(rows: readonly Row[], seeds: number): void {
  const path = fileURLToPath(baselinePath);
  const directory = mkdtempSync(path + '.tmp-');
  const draft = join(directory, 'table.json');
  try {
    writeFileSync(draft, toJson(rows, seeds));
    renameSync(draft, path);
    console.log(`Wrote ${path}`);
  } finally {
    rmSync(directory, { recursive: true, force: true });
  }
}

function main(): void {
  const { seeds, save, force } = parseArgs(process.argv.slice(2));
  const oldRows = readTable();
  const start = performance.now();
  const rows = MISSIONS.map(mission => runRow(mission.id, seeds));
  printTable(rows, oldRows);
  if (save || force) saveTable(rows, seeds);
  console.log(`Total seconds: ${((performance.now() - start) / 1000).toFixed(1)}`);
}

try {
  main();
} catch (error) {
  console.error(error instanceof Error ? error.message : error);
  process.exitCode = 1;
}
