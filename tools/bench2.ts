import { fileURLToPath } from 'node:url';
import { rndRange, rngNew } from '../src/core/rng.ts';
import { NEUTRAL } from '../src/core2/bot2.ts';
import { eyeOf } from '../src/core2/data/index.ts';
import { lineOfSight } from '../src/core2/los.ts';
import type { Scenario2 } from '../src/core2/scenario.ts';
import { step2 } from '../src/core2/step.ts';
import type { Vec2 } from '../src/core2/types.ts';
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
      id: nextId++, kind: 'sandbag_wall',
      shape: { kind: 'box', ...scatter(), ...sandbag },
    })),
    objectives: [],
  };
}

function main(): number {
  const warmup = 300;
  const samples = 3000;
  const budget = 4;
  const sightLines = 60;
  const scenario = crowdScenario();
  const world = createWorld2(scenario, 7);
  // Standing observers can see over low sandbags. Prone observers can be blocked by them.
  world.foes.slice(0, sightLines).forEach((foe, index) => {
    if (index % 2 === 1) foe.stance = 'prone';
  });
  const east = { ...NEUTRAL, mx: 1 };
  const west = { ...NEUTRAL, mx: -1 };
  const times: number[] = [];
  const home = scenario.soldier;
  const distanceSquared = (a: Vec2, b: Vec2) => (a.x - b.x) ** 2 + (a.y - b.y) ** 2;
  const targets = scenario.cover.map(({ shape }) => shape.kind === 'box'
    ? { x: shape.x + shape.w / 2, y: shape.y + shape.h / 2 }
    : shape);
  const target = targets.sort((a, b) => distanceSquared(a, home) - distanceSquared(b, home))[0];
  if (!target) throw new Error('Crowd has no cover to approach');
  let approaching = true;
  let bumps = 0;
  let sightTime = 0;
  let visible = 0;
  let blocked = 0;

  for (let tick = 0; tick < warmup + samples; tick++) {
    if (world.status !== 'playing') throw new Error(`Crowd stopped at tick ${world.tick}`);
    if (tick < warmup) {
      const input = Math.floor(tick / 150) % 2 === 0 ? east : west;
      step2(world, input);
    } else {
      const destination = approaching ? target : home;
      const { pos } = world.soldier;
      const length = Math.sqrt(distanceSquared(pos, destination)) || 1;
      const input = {
        ...NEUTRAL, mx: (destination.x - pos.x) / length, my: (destination.y - pos.y) / length, sprint: approaching,
      };
      const start = performance.now();
      step2(world, input);
      const sightStart = performance.now();
      const { soldier } = world;
      const soldierHeight = eyeOf(soldier);
      for (let line = 0; line < sightLines; line++) {
        const foe = world.foes[line];
        if (!foe) throw new Error(`Crowd needs ${sightLines} foes for sight at tick ${world.tick}`);
        if (lineOfSight(world, foe.pos, eyeOf(foe), soldier.pos, soldierHeight)) visible += 1;
        else blocked += 1;
      }
      const end = performance.now();
      sightTime += end - sightStart;
      times.push(end - start);
      if (soldier.coverBumped) {
        bumps += 1;
        approaching = false;
      } else if (!approaching && distanceSquared(soldier.pos, home) < 1) {
        approaching = true;
      }
    }
    if (world.tick !== tick + 1) throw new Error(`Crowd failed to advance from tick ${tick}`);
  }

  const p99 = percentile(times, 99);
  const share = 100 * sightTime / times.reduce((total, time) => total + time, 0);
  console.log(`bench2 foes ${scenario.foes.length} items ${scenario.items.length} p99 ${p99} ms budget ${budget} bumps ${bumps}`
    + ` sight lines ${sightLines} sight share ${share.toFixed(2)}% visible ${visible} blocked ${blocked}`);
  const allLinesTraced = visible + blocked === samples * sightLines;
  return bumps > 0 && allLinesTraced && visible > 0 && blocked > 0
    && Number.isFinite(share) && Number.isFinite(p99) && p99 < budget ? 0 : 1;
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  try {
    process.exitCode = main();
  } catch (error) {
    console.error(error instanceof Error ? error.message : String(error));
    process.exitCode = 1;
  }
}
