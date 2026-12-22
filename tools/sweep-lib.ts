import { MISSIONS } from '../src/core/data/missions.ts';
import { runMission } from '../src/core/run.ts';
import type { RunResult } from '../src/core/types.ts';

export type Row = {
  id: number;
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

export function summarise(id: number, results: readonly Run[]): Row {
  return {
    id,
    wins: results.filter(run => run.won).length,
    seeds: results.length,
    seconds: median(results.map(run => run.seconds)),
    kills: median(results.map(run => run.kills)),
    level: median(results.map(run => run.level)),
    pace: median(results.map(({ level, seconds }) => seconds > 0 ? (level - 1) * 60 / seconds : 0)),
  };
}

export type Pilot = NonNullable<Parameters<typeof runMission>[3]>;

export function runRow(id: number, seeds: number, pilot?: Pilot): Row {
  const results = Array.from({ length: seeds }, (_, index) => runMission(id, 1999 + index, 0, pilot).result);
  return summarise(id, results);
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
