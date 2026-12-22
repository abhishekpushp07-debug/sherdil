import { availableParallelism } from 'node:os';
import { isMainThread, parentPort, Worker } from 'node:worker_threads';
import { botWith, type Taste } from '../src/core/bot.ts';
import { MISSIONS } from '../src/core/data/missions.ts';
import { runRow, type Row } from './sweep-lib.ts';

export type Job = { id: number; seeds: number; taste: Taste };

export function jobs(seeds: number, second: number): Job[] {
  const list: Job[] = [];
  // Later missions usually have larger waves. Start those first and let a
  // free worker pick up the next ticket without waiting for a whole batch.
  for (const taste of ['saathi','weapons'] as const) {
    const n = taste === 'saathi' ? seeds : second;
    if (n) for (const { id } of [...MISSIONS].reverse()) list.push({ id, seeds:n, taste });
  }
  return list;
}

export function play({ id, seeds, taste }: Job): Row {
  return runRow(id, seeds, botWith(taste), taste);
}

if (!isMainThread && parentPort) {
  const port = parentPort;
  port.on('message', (job: Job) => port.postMessage(play(job)));
}

// Reuse each engine instance for subsequent missions. Each simulation still
// creates its own world and starts at seed 1999, independent of queue order.
export async function parallel(list: readonly Job[]): Promise<Row[]> {
  let cursor = 0;
  const result: Row[] = [];
  const pool: Worker[] = [];
  function run(worker: Worker): Promise<void> {
    return new Promise((resolve, reject) => {
      function next() {
        const task = list[cursor++];
        if (!task) return resolve();
        worker.postMessage(task);
      }
      worker.once('error',reject);
      worker.once('exit',code => reject(new Error('Sweep worker stopped early with code '+code)));
      worker.on('message',(row: Row) => {
        result.push(row);
        next();
      });
      next();
    });
  }
  try {
    const count = Math.min(list.length,Math.max(1,availableParallelism()-1));
    for (let i=0; i<count; ++i) pool.push(new Worker(new URL('./sweep-worker.ts',import.meta.url)));
    await Promise.all(pool.map(run));
    return result.sort((a,b) => a.id-b.id || a.taste.localeCompare(b.taste));
  } finally {
    await Promise.all(pool.map(worker => worker.terminate()));
  }
}
