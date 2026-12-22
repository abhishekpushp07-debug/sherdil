// node tools/endless-baseline.ts -> fixed-seed Endless bot survival and median.
import { fileURLToPath } from 'node:url';
import { ENDLESS } from '../src/core/data/missions.ts';
import { runMission } from '../src/core/run.ts';
import type { RunResult } from '../src/core/types.ts';

type BaselineRow = Pick<RunResult, 'seed' | 'seconds' | 'kills' | 'level'> & { capped: boolean };

export function baselineLines(rows: readonly BaselineRow[]): string[] {
  const times = rows.map(({ seconds }) => seconds).sort((a, b) => a - b);
  const lower = times[Math.floor((times.length - 1) / 2)];
  const upper = times[Math.floor(times.length / 2)];
  if (lower === undefined || upper === undefined) throw new Error('No Endless runs to summarize');
  const median = (lower + upper) / 2;
  return [
    ...rows.map(({ seed, seconds, kills, level, capped }) =>
      `Seed ${seed}  ${seconds.toFixed(1)} s  ${kills} kills  level ${level}${capped ? '  (time cap)' : ''}`),
    `Median  ${median} s`,
  ];
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const rows = Array.from({ length: 10 }, (_, i) => {
    const { result, world } = runMission(ENDLESS.id, 1999 + i);
    return { ...result, capped: world.status === 'playing' || world.status === 'choosing' };
  });
  console.log(baselineLines(rows).join('\n'));
}
