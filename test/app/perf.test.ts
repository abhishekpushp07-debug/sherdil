import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { addSample, overlayText, perfFrame, perfNew, summary, timed, type PerfWindow } from '../../src/app/perf.ts';
import { stressScene, stressTick } from '../../src/app/stress.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { step } from '../../src/core/sim.ts';
import { fxNew, fxStep, stainAlpha } from '../../src/render/fx.ts';

test('perf window: average and worst of known samples', () => {
  const numbers: PerfWindow = Array.from({ length: 20 }, (_, i) => 20 - i);
  const before = [...numbers];
  assert.deepEqual(summary(numbers), { avg: 10.5, p95: 19 });
  assert.deepEqual(numbers, before);
  assert.deepEqual(summary([]), { avg: 0, p95: 0 });
  assert.deepEqual(summary([7]), { avg: 7, p95: 7 });
  const full = Array.from({ length: 120 }, (_, i) => i);
  const next = addSample(full, 120);
  assert.equal(next.length, 120);
  assert.equal(next[0], 1);
  assert.equal(next.at(-1), 120);
  assert.equal(full[0], 0);
  assert.equal(addSample(full, -1), full);
  assert.equal(addSample(full, Infinity), full);
});

test('perf timed: the wrapper records one sample from a fake clock', () => {
  let clock = 20;
  let reads = 0;
  const now = () => { reads++; return clock; };
  const initial = [4];
  assert.deepEqual(timed(initial, now, () => { clock += 3.5; }, true), [4, 3.5]);
  assert.equal(timed(initial, now, () => { clock += 2; }, false), initial);
  assert.equal(clock, 25.5);
  assert.equal(reads, 2);
  const perf = perfNew();
  assert.equal(perfFrame(perf, 1000), false);
  for (let i = 1; i < 30; i++) assert.equal(perfFrame(perf, 1000 + i * 16.6), false);
  perf.ticks = 15;
  assert.equal(perfFrame(perf, 1500), true);
  assert.equal(perf.tps, 30);
  assert.equal(perf.fps, 60);
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.equal(main.match(/\btimed\(/g)?.length, 2);
});

test('perf label: the overlay text shows four numbers', () => {
  assert.deepEqual(overlayText({ avg: 1.1, p95: 2.2 }, { avg: 3.3, p95: 4.4 }, 29.8, 54.5), [
    '30 TPS   55 FPS',
    'Step avg 1.1 ms   p95 2.2 ms',
    'Draw CPU avg 3.3 ms   p95 4.4 ms',
  ]);
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /\boverlayText\(/);
});

test('stress scene: the world starts with 200 enemies', () => {
  const world = stressScene();
  const again = stressScene();
  assert.equal(world.m.id, 6);
  assert.deepEqual(world.enemies, again.enemies);
  assert.equal(world.enemies.length, 200);
  assert.equal(world.m.maxAlive, 200);
  assert.notEqual(world.m, missionById(6));
  assert.ok(missionById(6).maxAlive < 200);
  for (let i = 0; i < 300; i++) {
    const input = { mx: i % 60 < 30 ? .7 : -.7, my: .5, pick: -1 };
    step(world, input);
    stressTick(world);
  }
  assert.equal(world.tick, 300);
  assert.equal(world.status, 'playing');
  assert.equal(world.enemies.length, 200);
  assert.equal(world.p.hp, world.p.maxHp);
  world.enemies.pop();
  world.status = 'lost';
  world.p.hp = 0;
  stressTick(world);
  assert.equal(world.status, 'playing');
  assert.equal(world.enemies.length, 200);
  assert.equal(world.p.hp, world.p.maxHp);
});

test('decal cap: the oldest stain is dropped at the limit', () => {
  const fx = fxNew(true, { maxDecals: 3 });
  const stain = (x: number) => ({ type: 'kill', kind: 'sipahi', pos: { x, y: 5 } } as const);
  fxStep(fx, [stain(1), stain(2)]);
  const before = stainAlpha(fx.decals[1]!.age);
  fxStep(fx, [stain(3), stain(4)]);
  assert.deepEqual(fx.decals.map(decal => decal.x), [2, 3, 4]);
  assert.ok(stainAlpha(fx.decals[0]!.age) < before);
  assert.equal(fxNew().maxDecals, 220);
  const none = fxNew(true, { maxDecals: 0 });
  fxStep(none, [stain(1)]);
  assert.equal(none.decals.length, 0);
});
