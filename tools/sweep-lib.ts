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
