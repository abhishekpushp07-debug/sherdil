import type { Taste } from '../src/core/bot.ts';
import { MISSIONS } from '../src/core/data/missions.ts';
import { runMission } from '../src/core/run.ts';
import type { RunResult } from '../src/core/types.ts';

export type Row = {
  id: number;
  taste: Taste;
  wins: number;
  seeds: number;
  seconds: number;
  kills: number;
  level: number;
  pace: number;
};

type Run = Pick<RunResult, 'won' | 'seconds' | 'kills' | 'level'>;

function median(values: number[]): number {
  return values.sort((a, b) => a - b)[Math.floor(values.length / 2)] ?? 0;
}

export function summarise(id: number, results: readonly Run[], taste: Taste = 'saathi'): Row {
  return {
    id,
    taste,
    wins: results.filter(run => run.won).length,
    seeds: results.length,
    seconds: median(results.map(run => run.seconds)),
    kills: median(results.map(run => run.kills)),
    level: median(results.map(run => run.level)),
    pace: median(results.map(({ level, seconds }) => seconds > 0 ? (level - 1) * 60 / seconds : 0)),
  };
}

export type Pilot = NonNullable<Parameters<typeof runMission>[3]>;

export function runRow(id: number, seeds: number, pilot?: Pilot, taste: Taste = 'saathi'): Row {
  const results = Array.from({ length: seeds }, (_, index) => runMission(id, 1999 + index, 0, pilot).result);
  return summarise(id, results, taste);
}

export function formatTable(rows: readonly Row[]): string {
  const names = rows.map(row => MISSIONS.find(mission => mission.id === row.id)?.name ?? String(row.id));
  const width = Math.max('Mission'.length, ...names.map(name => name.length));
  const lines = [`ID ${'Mission'.padEnd(width)}  Wins  Seconds  Kills  Level    Pace`];
  for (const [index, row] of rows.entries()) {
    const cells = [
      String(row.id).padStart(2),
      names[index]!.padEnd(width),
      `${row.wins}/${row.seeds}`.padStart(5),
      String(row.seconds).padStart(8),
      String(row.kills).padStart(6),
      String(row.level).padStart(6),
      row.pace.toFixed(2).padStart(7),
    ];
    lines.push(cells.join(' '));
  }
  return lines.join('\n');
}

type SavedTable = { kind: 'ok'; rows: Row[]; seeds: number } | { kind: 'bad'; reason: string };

export function toJson(rows: readonly Row[], seeds: number): string {
  return JSON.stringify({ version: 1, seeds, rows: rows.filter(row => row.taste === 'saathi') }, null, 2) + '\n';
}

function isTableRow(value: unknown, seeds: number): value is Omit<Row, 'taste'> {
  if (typeof value !== 'object' || value === null) return false;
  const row = value as Record<string, unknown>;
  const { id, wins, seconds, kills, level, pace } = row;
  return typeof id === 'number' && Number.isSafeInteger(id) && id > 0
    && typeof wins === 'number' && Number.isSafeInteger(wins) && wins >= 0 && wins <= seeds
    && row.seeds === seeds && (row.taste === undefined || row.taste === 'saathi')
    && typeof seconds === 'number' && Number.isFinite(seconds) && seconds >= 0
    && typeof kills === 'number' && Number.isSafeInteger(kills) && kills >= 0
    && typeof level === 'number' && Number.isSafeInteger(level) && level >= 0
    && typeof pace === 'number' && Number.isFinite(pace) && pace >= 0;
}

export function fromJson(text: string): SavedTable {
  let value: unknown;
  try {
    value = JSON.parse(text);
  } catch {
    return { kind: 'bad', reason: 'Invalid JSON' };
  }
  if (typeof value !== 'object' || value === null) return { kind: 'bad', reason: 'Expected a table object' };
  const { version, seeds, rows } = value as Record<string, unknown>;
  if (version !== 1) return { kind: 'bad', reason: 'Unsupported table version' };
  if (typeof seeds !== 'number' || !Number.isSafeInteger(seeds) || seeds < 1) {
    return { kind: 'bad', reason: 'Invalid seed count' };
  }
  if (!Array.isArray(rows) || !rows.every(row => isTableRow(row, seeds))) {
    return { kind: 'bad', reason: 'Invalid mission rows' };
  }
  if (new Set(rows.map(row => row.id)).size !== rows.length) {
    return { kind: 'bad', reason: 'Duplicate mission IDs' };
  }
  return { kind: 'ok', rows: rows.map(row => ({ ...row, taste: 'saathi' })), seeds };
}

export type RowDiff = { kind: 'new'; id: number } | {
  kind: 'diff';
  id: number;
  before: Row;
  after: Row;
  wins: number;
  secondsPercent: number | null;
  pacePercent: number | null;
};

function percentChange(before: number, after: number) {
  return before > 0 ? (after - before) * 100 / before : null;
}

export function diffRows(oldRows: readonly Row[], newRows: readonly Row[]): RowDiff[] {
  const key = (row: Row) => `${row.id}:${row.taste}`;
  const byId = new Map(oldRows.map(row => [key(row), row]));
  return newRows.map(after => {
    const before = byId.get(key(after));
    if (!before) return { kind: 'new', id: after.id };
    return {
      kind: 'diff', id: after.id, before, after, wins: after.wins - before.wins,
      secondsPercent: percentChange(before.seconds, after.seconds),
      pacePercent: percentChange(before.pace, after.pace),
    };
  });
}

export function parseArgs(argv: readonly string[]) {
  const options: { seeds:number; second:number; save:boolean; force:boolean; verify?:boolean } = { seeds: 10, second: 4, save: false, force: false };
  for (let index = 0; index < argv.length; index++) {
    switch (argv[index]) {
      case '--seeds':
        options.seeds = Number(argv[++index]);
        if (!Number.isSafeInteger(options.seeds) || options.seeds < 1) {
          throw new Error('--seeds requires a positive integer');
        }
        break;
      case '--second': {
        const count = argv[++index];
        options.second = count?.trim() ? Number(count) : NaN;
        if (!Number.isSafeInteger(options.second) || options.second < 0) {
          throw new Error('--second requires a nonnegative integer');
        }
        break;
      }
      case '--verify': options.verify = true; break;
      case '--save': options.save = true; break;
      case '--force-save': options.force = true; break;
      default: throw new Error(`Unknown option: ${argv[index]}`);
    }
  }
  if (options.verify && (options.save || options.force)) throw new Error('--verify is read-only');
  return options;
}

export type Failure = {
  id: number;
  kind: 'wins' | 'time' | 'pace';
  before: number | null;
  after: number;
  limit: number;
};

export function failures(rows: readonly Row[], diffs: readonly RowDiff[]): Failure[] {
  const failed: Failure[] = [];
  const byId = new Map(diffs.map(diff => [diff.id, diff]));
  for (const row of rows) {
    if (row.seeds === 0 || row.wins * 10 >= row.seeds * 3) continue;
    const diff = byId.get(row.id);
    const before = diff?.kind === 'diff' ? diff.before.wins / diff.before.seeds : null;
    failed.push({ id: row.id, kind: 'wins', before, after: row.wins / row.seeds, limit: .3 });
  }
  // Allow only floating-point noise at the exact threshold.
  const over = (value: number | null, limit: number) =>
    value !== null && Math.abs(value) - limit > 4 * Number.EPSILON * limit;
  for (const diff of diffs) {
    if (diff.kind !== 'diff' || diff.before.seeds !== diff.after.seeds) continue;
    if (over(diff.secondsPercent, 25)) {
      failed.push({ id: diff.id, kind: 'time', before: diff.before.seconds, after: diff.after.seconds, limit: 25 });
    }
    if (over(diff.pacePercent, 20)) {
      failed.push({ id: diff.id, kind: 'pace', before: diff.before.pace, after: diff.after.pace, limit: 20 });
    }
  }
  return failed;
}

export function spread(rows: readonly Row[]) {
  const alternate = new Map(rows.filter(row => row.taste === 'weapons').map(row => [row.id, row]));
  return rows.flatMap(row => {
    if (row.taste !== 'saathi' || row.seeds === 0) return [];
    const second = alternate.get(row.id);
    if (!second || second.seeds === 0) return [];
    const votes = second.wins * row.seeds - row.wins * second.seeds;
    const total = second.seeds * row.seeds;
    return [{
      id: row.id,
      winShare: votes / total,
      seconds: second.seconds - row.seconds,
      marked: Math.abs(votes) * 10 > total * 3,
    }];
  });
}

export function sameRows(a: readonly Row[], b: readonly Row[]): boolean {
  if (a.length !== b.length) return false;
  function ordered(rows: readonly Row[]) {
    return [...rows].sort((x,y) => x.id-y.id || x.taste.localeCompare(y.taste));
  }
  const other = ordered(b);
  return ordered(a).every((x,i) => {
    const y = other[i]!;
    return x.id === y.id && x.taste === y.taste && x.seeds === y.seeds && x.wins === y.wins
      && x.seconds === y.seconds && x.kills === y.kills && x.level === y.level && x.pace === y.pace;
  });
}
