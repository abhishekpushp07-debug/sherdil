import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { addSample, overlayText, perfFrame, perfNew, summary, timed, type PerfWindow } from '../../src/app/perf.ts';
import { stressScene, stressTick } from '../../src/app/stress.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { step } from '../../src/core/sim.ts';
import { fxNew, fxStep, fxWatch, setFxLimits, stainAlpha } from '../../src/render/fx.ts';
import { planCache } from '../../src/render/plan.ts';
import { fakeCanvas } from './fake-canvas.ts';
import { chooseTier, fieldRenderUnits, nextTier, QUALITY, qualityFrame, qualityNew } from '../../src/app/quality.ts';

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

test('particle cap: a large blast stays at the limit', () => {
  const fx = fxNew(false, { maxSparks: 14 });
  const hits = Array.from({ length: 50 }, (_, index) => ({
    type: 'kill', kind: 'tez', pos: { x: 100 * index, y: 5 },
  } as const));
  fxStep(fx, [{ type: 'boom', pos: { x: 1, y: 3 }, r: 150, tag: 'shell' }, ...hits]);
  assert.equal(fxNew().maxSparks, 300);
  assert.equal(fx.sparks.length, 14);
  assert.ok(fx.sparks.every(spark => spark.life > 0 && spark.x > 4695));
  assert.equal(fx.booms.length, 1);
  setFxLimits(fx, { maxSparks: 4 });
  assert.equal(fx.sparks.length, 4);
  assert.ok(fx.sparks.every(spark => spark.life > 0 && spark.x > 4895));
  setFxLimits(fx, { maxSparks: 9 });
  assert.equal(fx.sparks.length, 9);
  assert.equal(fx.sparks.filter(spark => spark.life > 0).length, 4);
  setFxLimits(fx, { maxDecals: 0, maxSparks: 0 });
  fxStep(fx, hits);
  assert.equal(fx.sparks.length, 0);
  assert.equal(fx.booms.length, 1);
});

test('quality choose: 8 ms is high, 14 is middle, 22 is low', () => {
  assert.equal(chooseTier(8), 'high');
  assert.equal(chooseTier(14), 'middle');
  assert.equal(chooseTier(22), 'low');
  assert.equal(chooseTier(11), 'middle');
  assert.equal(chooseTier(17), 'low');
  assert.equal(chooseTier(), 'high');
  assert.equal(chooseTier(Number.NaN), 'high');
  assert.ok(QUALITY.low.renderScale < QUALITY.middle.renderScale && QUALITY.middle.renderScale < QUALITY.high.renderScale);
  assert.equal(QUALITY.high.renderScale, 1);
});

test('quality window: the tier is decided once after five seconds', () => {
  let quality = qualityFrame(qualityNew(), 0, 130);
  for (let time = 100; time <= 2000; time += 100) quality = qualityFrame(quality, time, 14);
  quality = qualityFrame(quality, 2500, null);
  assert.equal(quality.activeMs, 2000);
  quality = qualityFrame(quality, 30000, 130);
  for (let time = 30100; time < 33000; time += 100) quality = qualityFrame(quality, time, 14);
  assert.equal(quality.decision, null);
  const decided = qualityFrame(quality, 33000, 14);
  assert.deepEqual(decided.decision, { tier: 'middle', p95: 14 });
  assert.equal(qualityFrame(decided, 35000, 300), decided);
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /\bqualityFrame\(/);
  assert.match(main, /\bsetFxLimits\(/);
});

test('quality cycle: high goes to middle, low and back', () => {
  assert.equal(nextTier('high'), 'middle');
  assert.equal(nextTier('middle'), 'low');
  assert.equal(nextTier('low'), 'high');
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /\bnextTier\(/);
  assert.match(main, /\bvalley\.fieldPixelWidth\(/);
});

test('memory lists: 18000 ticks of effects stay within limits', () => {
  const fx = fxNew();
  const world = stressScene();
  const enemy = world.enemies[0]!;
  world.enemies = [enemy];
  const pos = { x: 10, y: 20 };
  const events = [
    { type: 'kill', kind: 'sipahi', pos },
    { type: 'boom', pos, r: 140, tag: 'shell' },
    { type: 'rail', a: pos, b: { x: 26, y: 39 }, side: 'them' },
  ] as const;
  for (let tick = 0; tick < 18000; tick++) {
    world.tick = tick;
    enemy.id = tick;
    fxStep(fx, events);
    fxWatch(fx, world);
    assert.ok(fx.decals.length <= 220 && fx.sparks.length <= 300);
    assert.ok(fx.booms.length <= 60 && fx.rails.length <= 40 && fx.falls.length <= 40);
    assert.equal(fx.enemyHits.size, 1);
  }
  assert.equal(fx.decals.length, 220);

  const { c, marks } = fakeCanvas();
  const plans = planCache((width, height) => {
    marks.length = 0;
    return { width, height, getContext: () => c } as unknown as HTMLCanvasElement;
  });
  const plan = { ...missionById(1), obstacles: [], placed: [], boxes: [] };
  const first = plans.get(plan);
  for (let id = 2; id <= 64; id++) plans.get({ ...plan, id });
  assert.equal(plans.get(plan), first);
  const latest = { ...plan, id: 65 };
  const last = plans.get(latest);
  assert.notEqual(plans.get(plan), first);
  assert.equal(plans.get(latest), last);
});

test('quality backing: preserve native pixels and keep the field inside the budget', () => {
  assert.equal(fieldRenderUnits(720, 1, 1), 80);
  assert.equal(fieldRenderUnits(540, 1, .82), 50);
  assert.equal(fieldRenderUnits(391, 1, .82), 43);
  assert.equal(fieldRenderUnits(360, 2, .90), 72);
  assert.equal(fieldRenderUnits(0, 1, .82), 0);
  for (let width=240;width<=1080;width+=7) {
    const scales = [1,.9,.82].map(s=>fieldRenderUnits(width,1,s));
    const [high,middle,low] = scales;
    assert.ok(high!*9<=width && high!<=80 && high!>=middle! && middle!>=low!);
    assert.ok(low!>=Math.min(high!,50));
  }
});
