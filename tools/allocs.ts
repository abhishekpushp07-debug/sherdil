import { performance } from 'node:perf_hooks';
import { botInput } from '../src/core/bot.ts';
import { DT } from '../src/core/data/arsenal.ts';
import { ENDLESS, expectedLoadout, missionById } from '../src/core/data/missions.ts';
import { createWorld, step } from '../src/core/sim.ts';
import type { World } from '../src/core/types.ts';

type Frame = Pick<World, 'enemies' | 'shots' | 'blasts' | 'pickups' | 'events'>;

/** Prime once before stepping, then sample after each step. Only identities visible at sampling time count. */
export function countNew(): (frame: Frame) => number {
  const seen = new WeakSet<object>();
  function visit(item: object): number {
    if (seen.has(item)) return 0;
    seen.add(item);
    return 1;
  }

  return ({ enemies, shots, blasts, pickups, events }) => {
    let total = visit(enemies) + visit(shots) + visit(blasts) + visit(pickups) + visit(events);
    for (const e of enemies) total += visit(e) + visit(e.pos) + (e.aimAt ? visit(e.aimAt) : 0);
    for (const s of shots) total += visit(s) + visit(s.pos) + visit(s.vel) + visit(s.hit);
    for (const b of blasts) total += visit(b) + visit(b.pos);
    for (const p of pickups) total += visit(p) + visit(p.pos);
    for (const event of events) {
      total += visit(event);
      if ('pos' in event) total += visit(event.pos);
      if (event.type === 'rail') total += visit(event.a) + visit(event.b);
    }
    return total;
  };
}

function measure(id: number, tickLimit: number, keepAlive: boolean) {
  const mission = missionById(id);
  const loadout = expectedLoadout(id);
  let ticks = 0, steps = 0, runs = 0, total = 0, highest = 0, milliseconds = 0;
  while (ticks < tickLimit) {
    const world = createWorld(mission, 1999 + runs, loadout);
    const count = countNew();
    count(world);
    runs++;
    while (ticks < tickLimit && (world.status === 'playing' || world.status === 'choosing')) {
      const playing = world.status === 'playing';
      if (keepAlive) world.p.hp = world.p.maxHp;
      const input = botInput(world);
      const start = performance.now();
      step(world, input);
      milliseconds += performance.now() - start;
      const added = count(world);
      total += added;
      highest = Math.max(highest, added);
      steps++;
      if (playing) ticks++;
    }
  }
  return { ticks, steps, runs, mean: total / steps, highest, milliseconds };
}

function main(): void {
  const [, , mission, seconds, option, ...extra] = process.argv;
  const id = mission?.toLowerCase() === 'endless' ? ENDLESS.id : Number(mission);
  const tickLimit = Math.ceil(Number(seconds) / DT);
  if (!Number.isSafeInteger(id) || id < 1 || !Number.isSafeInteger(tickLimit) || tickLimit < 1
    || (option !== undefined && option !== '--alive') || extra.length > 0) {
    console.error('Use node tools/allocs.ts <mission|endless> <seconds> [--alive]');
    process.exitCode = 1;
    return;
  }

  try {
    const result = measure(id, tickLimit, option === '--alive');
    const label = id === ENDLESS.id ? 'Endless' : `Mission ${id}`;
    console.log(`${label}: ${(result.ticks * DT).toFixed(3)} simulated seconds, ${result.ticks} playing ticks, ${result.steps} sampled steps, ${result.runs} runs`);
    console.log(`New identities per step: mean ${result.mean.toFixed(3)}, highest ${result.highest}`);
    console.log(`Rule step time: ${result.milliseconds.toFixed(3)} ms total, ${(result.milliseconds / result.steps).toFixed(5)} ms per step`);
  } catch (error) {
    console.error(error instanceof Error ? error.message : String(error));
    process.exitCode = 1;
  }
}

if (import.meta.main) main();
