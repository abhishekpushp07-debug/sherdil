import { fileURLToPath } from 'node:url';
import { rndRange, rngNew } from '../src/core/rng.ts';
import { NEUTRAL } from '../src/core2/bot2.ts';
import type { Scenario2 } from '../src/core2/scenario.ts';
import { step2 } from '../src/core2/step.ts';
import { createWorld2 } from '../src/core2/world.ts';
import { percentile } from './bench.ts';

export function crowdScenario(): Scenario2 {
  const size = { w: 400, h: 600 };
  const clearStrip = 20;
  const soldier = { x: size.w / 2, y: size.h - clearStrip };
  const sandbag = { w: 2, h: 0.6 };
  const rng = rngNew(7);
  const scatter = () => ({
    x: rndRange(rng, 0, size.w - sandbag.w),
    y: rndRange(rng, 0, soldier.y - clearStrip),
  });
  let nextId = 1;

  return {
    id: 'crowd',
    size,
    soldier,
    foes: Array.from({ length: 200 }, () => ({
      id: nextId++, kind: 'bandookchi', pos: scatter(), routine: { k: 'stand' },
    })),
    items: Array.from({ length: 400 }, () => ({
      id: nextId++, itemId: 'bandage', pos: scatter(), count: 1,
    })),
    cover: Array.from({ length: 150 }, () => ({
      id: nextId++, kind: 'sandbag_wall', height: 'low', material: 'sandbag', hp: 0,
      shape: { kind: 'box', ...scatter(), ...sandbag },
    })),
    objectives: [],
  };
}

function main(): number {
  const warmup = 300;
  const samples = 3000;
  const budget = 4;
  const scenario = crowdScenario();
  const world = createWorld2(scenario, 7);
  const east = { ...NEUTRAL, mx: 1 };
  const west = { ...NEUTRAL, mx: -1 };
  const times: number[] = [];

  for (let tick = 0; tick < warmup + samples; tick++) {
    if (world.status !== 'playing') throw new Error(`Crowd stopped at tick ${world.tick}`);
    const input = Math.floor(tick / 150) % 2 === 0 ? east : west;
    if (tick < warmup) {
      step2(world, input);
    } else {
      const start = performance.now();
      step2(world, input);
      times.push(performance.now() - start);
    }
    if (world.tick !== tick + 1) throw new Error(`Crowd failed to advance from tick ${tick}`);
  }

  const p99 = percentile(times, 99);
  console.log(`bench2 foes ${scenario.foes.length} items ${scenario.items.length} p99 ${p99} ms budget ${budget}`);
  return Number.isFinite(p99) && p99 < budget ? 0 : 1;
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  try {
    process.exitCode = main();
  } catch (error) {
    console.error(error instanceof Error ? error.message : String(error));
    process.exitCode = 1;
  }
}
