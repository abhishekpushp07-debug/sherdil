import { availableParallelism } from 'node:os';
import { existsSync, mkdtempSync, readFileSync, renameSync, rmSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { jobs, parallel, play } from './sweep-worker.ts';
import { diffRows, failures, formatTable, fromJson, parseArgs, sameRows, spread, toJson, type Row, type RowDiff } from './sweep-lib.ts';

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

function printTable(rows: readonly Row[], diffs: readonly RowDiff[] | undefined): void {
  const [heading, ...lines] = formatTable(rows).split('\n');
  if (!diffs) {
    console.log([heading, ...lines].join('\n'));
    return;
  }
  console.log(heading + '   Δ Wins    Δ Time    Δ Pace');
  function percent(value: number | null) {
    return value === null ? 'new' : signed(Number(value.toFixed(2)), '%');
  }
  for (const [index, diff] of diffs.entries()) {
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

async function main(): Promise<void> {
  const { seeds, second, save, force, verify } = parseArgs(process.argv.slice(2));
  const oldRows = verify ? undefined : readTable();
  const start = performance.now();
  const list = jobs(seeds,second);
  const results = await parallel(list);
  // Verification compares implementations only. It neither loads nor changes
  // the approved balance table. Ordinary sweeps always enforce the win rules.
  if (verify) {
    if (!sameRows(results,list.map(play))) throw new Error('parallel sweep differs from serial');
    console.log('parallel matches serial');
    return;
  }
  const rows = results.filter(row => row.taste === 'saathi');
  const secondRows = results.filter(row => row.taste === 'weapons');
  const diffs = oldRows ? diffRows(oldRows, rows) : undefined;
  printTable(rows, diffs);
  if (secondRows.length > 0) {
    console.log('Weapons-first pilot');
    console.log(formatTable(secondRows));
    console.log('Spread (weapons minus saathi)    Wins (pp)   Seconds');
    for (const difference of spread([...rows, ...secondRows])) {
      const id = String(difference.id).padStart(2);
      const wins = signed(Number((difference.winShare * 100).toFixed(1))).padStart(10);
      const seconds = signed(Number(difference.seconds.toFixed(1))).padStart(8);
      console.log(`${id} ${wins} ${seconds}${difference.marked ? '  *' : ''}`);
    }
  }
  const failed = failures(rows, diffs ?? []);
  for (const { id, kind, before, after, limit } of failed) {
    console.error(`Mission ${id} ${kind} failure: old=${before ?? 'n/a'} new=${after} limit=${limit}`);
  }
  if (failed.length > 0) process.exitCode = 1;
  else console.log('sweep ok');
  if (force || (save && failed.length === 0)) saveTable(rows, seeds);
  const elapsed = (performance.now()-start)/1000;
  console.log(`Available CPUs: ${availableParallelism()}`);
  if (elapsed>180) console.warn('Warning: sweep exceeded the three-minute target');
  console.log(`Total seconds: ${elapsed.toFixed(1)}`);
}

try {
  await main();
} catch (error) {
  console.error(error instanceof Error ? error.message : error);
  process.exitCode = 1;
}
