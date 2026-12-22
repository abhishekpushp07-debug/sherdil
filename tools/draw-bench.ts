// Compare the overhead field renderer on the same host before and after a change.
// Measure painting only. World construction and effect updates stay outside the sample.
import { createCanvas } from '@napi-rs/canvas';
import { VIEW } from '../src/core/data/arsenal.ts';
import { ENEMY_KINDS } from '../src/core/data/enemies.ts';
import { expectedLoadout, missionById } from '../src/core/data/missions.ts';
import { tr } from '../src/core/data/strings.ts';
import { spawn } from '../src/core/foes.ts';
import { createWorld } from '../src/core/sim.ts';
import type { GameEvent } from '../src/core/types.ts';
import { drawWorld, type Ctx } from '../src/render/draw.ts';
import { fxNew, fxStep, fxWatch } from '../src/render/fx.ts';
import { camera } from '../src/render/navigation.ts';

const world = createWorld(missionById(18), 1999, expectedLoadout(18));
const cam = camera(world);
world.enemies.length = 0;
for (let i = 0; i < 220; i++) {
  const x = cam.x + 36 + i % 11 * 64, y = cam.y + 151 + Math.floor(i / 11) * 54;
  spawn(world, ENEMY_KINDS[i % 7]!, { x, y }, i * 0.19, false);
}
const fx = fxNew(), t = tr(2);
const ctx = createCanvas(VIEW.w, VIEW.h).getContext('2d') as unknown as Ctx;
const samples: number[] = [];
for (let frame = 0; frame < 330; frame++) {
  world.tick++;
  const events: GameEvent[] = [];
  for (let j = 0; j < 6; j++) {
    const { pos } = world.enemies[(frame * 17 + j * 37) % 220]!;
    events.push({ type: 'kill', kind: 'sipahi', pos });
    if (j < 3) events.push({ type: 'boom', tag: 'grenade', pos, r: 65 + j * 20 });
    if (j === 0) events.push({ type: 'rail', a: world.p.pos, b: pos, side: 'us' });
  }
  fxStep(fx, events, world.p.pos);
  fxWatch(fx, world);
  const start = performance.now();
  drawWorld(ctx, world, fx, t);
  ctx.getImageData(0, 0, 1, 1); // Flush pending raster work without a PNG encode.
  if (frame >= 30) samples.push(performance.now() - start);
}
samples.sort((a, b) => a - b);
const mean = samples.reduce((sum, ms) => sum + ms, 0) / samples.length;
const p99 = samples[Math.ceil(0.99 * samples.length) - 1]!;
console.log(`mean ${mean.toFixed(3)} ms, p99 ${p99.toFixed(3)} ms`);
