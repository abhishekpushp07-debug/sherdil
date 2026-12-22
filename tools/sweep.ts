import { existsSync, readFileSync } from 'node:fs';
import { MISSIONS } from '../src/core/data/missions.ts';
import { diffRows, formatTable, fromJson, runRow, type Row } from './sweep-lib.ts';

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

function main(): void {
  const arg = process.argv.indexOf('--seeds');
  const seeds = arg === -1 ? 10 : Number(process.argv[arg + 1]);
  if (!Number.isSafeInteger(seeds) || seeds < 1) throw new Error('--seeds requires a positive integer');
  const oldRows = readTable();
  const start = performance.now();
  const rows = MISSIONS.map(mission => runRow(mission.id, seeds));
  printTable(rows, oldRows);
  console.log(`Total seconds: ${((performance.now() - start) / 1000).toFixed(1)}`);
}

try {
  main();
} catch (error) {
  console.error(error instanceof Error ? error.message : error);
  process.exitCode = 1;
}
