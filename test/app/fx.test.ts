import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { botInput } from '../../src/core/bot.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { ENEMIES, ENEMY_KINDS } from '../../src/core/data/enemies.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { fingerprint } from '../../src/core/run.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { EnemyKind, GameEvent } from '../../src/core/types.ts';
import { fxNew as drawFxNew, fxStep as drawFxStep } from '../../src/render/draw.ts';
import { BLOOD, boomPose, drawBursts, drawHurt, drawStains, fxNew, fxStep, fxWatch, hurtAlpha, setBlood, stainAlpha } from '../../src/render/fx.ts';
import { PAL, type Ctx } from '../../src/render/paint.ts';

const kill = (kind: EnemyKind = 'sipahi'): GameEvent => ({ type: 'kill', kind, pos: { x: 60, y: 90 } });

test('fx: a kill leaves one stain and sparks', () => {
  assert.equal(drawFxNew, fxNew);
  assert.equal(drawFxStep, fxStep);
  const fx = fxNew();
  fxStep(fx, [kill()]);
  assert.equal(fx.decals.length, 1);
  assert.equal(fx.sparks.filter(s => s.life > 0).length, 6);
  assert.ok(fx.sparks.filter(s => s.life > 0).every(({ color }) => color === PAL.blood));
});

test('fx: draw functions paint effects', () => {
  const fills: string[] = [];
  const strokes: string[] = [];
  const stops: string[] = [];
  const rects: number[][] = [];
  let circles = 0;
  const fake = {
    globalAlpha: 1, fillStyle: '', strokeStyle: '',
    beginPath() {}, arc() { circles++; }, moveTo() {}, lineTo() {},
    fill() { fills.push(this.fillStyle); },
    stroke() { strokes.push(this.strokeStyle); },
    createRadialGradient: () => ({ addColorStop(_stop: number, colour: string) { stops.push(colour); } }),
    fillRect(...rect: number[]) { rects.push(rect); },
  };
  const c = fake as unknown as Ctx;
  const position = { x: 60, y: 90 };
  const fx = fxNew();
  fxStep(fx, [
    kill(), { type: 'rail', a: position, b: { x: 100, y: 90 }, side: 'us' },
    { type: 'boom', pos: position, r: 80, tag: 'shell' }, { type: 'hurt', amount: 5 },
  ]);
  drawStains(c, fx, position);
  assert.deepEqual(fills, [PAL.bloodDark, PAL.blood]);
  assert.equal(circles, 5);
  drawStains(c, fx, { x: 2000, y: 2000 });
  assert.equal(circles, 5);
  assert.equal(fake.globalAlpha, 1);

  fills.length = 0;
  drawBursts(c, fx, position);
  assert.deepEqual(strokes, [PAL.rail]);
  assert.deepEqual(fills, [...Array<string>(6).fill(PAL.blood), '#f6b93b', PAL.white]);
  assert.equal(fake.globalAlpha, 1);

  drawHurt(c, fx);
  assert.deepEqual(rects, [[0, 0, 720, 1280]]);
  assert.equal(stops.length, 2);
  assert.equal(stops[0], 'rgba(214,48,49,0)');
  assert.match(stops[1]!, /^rgba\(214,48,49,0\.[1-9]/);

  const source = readFileSync(new URL('../../src/render/draw.ts', import.meta.url), 'utf8');
  for (const name of ['drawStains', 'drawBursts', 'drawHurt']) assert.ok(source.includes(name + '('), name);
});

test('fx: blood table per enemy kind', () => {
  assert.deepEqual(Object.keys(BLOOD).sort(), [...ENEMY_KINDS].sort());
  for (const kind of ENEMY_KINDS) {
    const expected = kind === 'drone' || kind === 'bunker' ? null : { spray: 6, stain: 9 + 0.7 * ENEMIES[kind].radius };
    assert.deepEqual(BLOOD[kind], expected, kind);
  }
});

test('fx: kill follows the blood table', () => {
  for (const kind of ENEMY_KINDS) {
    const recipe = BLOOD[kind];
    if (!recipe) continue;
    const first = fxNew();
    const second = fxNew();
    fxStep(first, [kill(kind)]);
    fxStep(second, [kill(kind)]);
    assert.equal(first.sparks.filter(s => s.life > 0).length, recipe.spray, kind);
    assert.equal(first.decals.length, 1, kind);
    assert.equal(first.decals[0]?.r, recipe.stain, kind);
    assert.deepEqual(first, second, kind);
  }
});

test('fx: no blood for drone or bunker', () => {
  for (const kind of ['drone', 'bunker'] as const) {
    const fx = fxNew();
    fxStep(fx, [kill(kind)]);
    assert.deepEqual(fx.decals, [], kind);
    assert.equal(fx.sparks.filter(s => s.life > 0).length, 6, kind);
    assert.ok(fx.sparks.filter(s => s.life > 0).every(({ color }) => color !== PAL.blood && color === '#555'), kind);
  }
  const control = fxNew();
  fxStep(control, [kill()]);
  assert.equal(control.decals.length, 1);
});

test('fx: our soldiers never bleed', () => {
  const fx = fxNew();
  for (const amount of [1, 12, 90]) {
    fxStep(fx, [{ type: 'hurt', amount }]);
    assert.deepEqual(fx.decals, []);
    assert.deepEqual(fx.sparks.filter(s => s.life > 0), []);
    assert.ok(fx.hurt > 0);
  }
});

test('fx: blood switch clears old blood', () => {
  const fx = fxNew();
  fxStep(fx, [kill(), kill('drone')]);
  const grey = fx.sparks.filter(s => s.life > 0).filter(({ color }) => color !== PAL.blood);
  assert.equal(grey.length, 6);
  assert.equal(fx.decals.length, 1);
  assert.equal(fx.sparks.filter(s => s.life > 0).length, 12);

  setBlood(fx, false);
  assert.equal(fx.blood, false);
  assert.deepEqual(fx.decals, []);
  assert.deepEqual(fx.sparks.filter(s => s.life > 0), grey);
  fxStep(fx, [kill()]);
  assert.deepEqual(fx.decals, []);
  assert.equal(fx.sparks.filter(s => s.life > 0).length, 12);
  assert.ok(fx.sparks.filter(s => s.life > 0).every(({ color }) => color === '#555'));
});

test('fx: stains never exceed 220', () => {
  const fx = fxNew();
  fxStep(fx, Array.from({ length: 500 }, () => kill()));
  assert.equal(fx.decals.length, 220);
  assert.deepEqual(fx.decals.map(({ seed }) => seed), Array.from({ length: 220 }, (_, i) => i + 280));
  fxStep(fx, [kill()]);
  assert.equal(fx.decals.length, 220);
  assert.equal(fx.decals[0]?.seed, 281);
  assert.equal(fx.decals.at(-1)?.seed, 500);
});

test('fx: stains fade out in 25 seconds', () => {
  assert.deepEqual([0, 6.25, 12.5, 25, 26].map(stainAlpha), [0.75, 0.5625, 0.375, 0, 0]);
  const fx = fxNew();
  fxStep(fx, [kill()]);
  for (let tick = 1; tick < Math.round(24 / DT); tick++) fxStep(fx, []);
  assert.equal(fx.decals.length, 1);
  for (let tick = 0; tick < Math.round(2 / DT); tick++) fxStep(fx, []);
  assert.deepEqual(fx.decals, []);
});

test('fx: blast grows and core shrinks', () => {
  assert.deepEqual(boomPose(-1, 100), { disc: 50, core: 40, alpha: 1 });
  assert.deepEqual(boomPose(0, 100), { disc: 50, core: 40, alpha: 1 });
  assert.deepEqual(boomPose(0.2, 100), { disc: 75, core: 20, alpha: 0.5 });
  assert.deepEqual(boomPose(0.4, 100), { disc: 100, core: 0, alpha: 0 });
  assert.deepEqual(boomPose(1, 100), { disc: 100, core: 0, alpha: 0 });

  const fx = fxNew();
  fxStep(fx, [{ type: 'boom', pos: { x: 60, y: 90 }, r: 100, tag: 'grenade' }]);
  assert.equal(fx.booms[0]?.age, 0);
  for (let tick = 0; tick < 11; tick++) fxStep(fx, []);
  assert.ok(fx.booms[0]!.age < 0.4);
  fxStep(fx, []);
  assert.deepEqual(fx.booms, []);
});

test('fx: shake depends on size', () => {
  const boom = (r: number): GameEvent => ({ type: 'boom', pos: { x: 60, y: 90 }, r, tag: 'shell' });
  const hit: GameEvent = { type: 'hurt', amount: 5 };
  for (const [event, strength] of [[boom(100), 5], [boom(101), 9], [hit, 4]] as const) {
    const fx = fxNew();
    assert.equal(fx.shakeOn, true);
    fxStep(fx, [event]);
    assert.equal(fx.shake, strength);
    fxStep(fx, []);
    assert.equal(fx.shake, strength * 0.85);
  }

  const fx = fxNew();
  fxStep(fx, [boom(100), boom(101), hit, boom(101)]);
  assert.equal(fx.shake, 9);
  fx.shakeOn = false;
  fxStep(fx, [boom(101), hit]);
  assert.equal(fx.shake, 0);
  assert.ok(fx.hurt > 0);

  const label = STRINGS['settings.shake'];
  assert.equal(label?.length, 3);
  assert.ok(label?.every(value => value.trim().length > 0));
});

test('fx: hurt glow lasts 0.35 seconds', () => {
  assert.deepEqual([0, 0.175, 0.35].map(hurtAlpha), [0, 0.275, 0.55]);

  const fx = fxNew();
  const hit: GameEvent = { type: 'hurt', amount: 8 };
  fxStep(fx, [hit]);
  const first = hurtAlpha(fx.hurt);
  assert.equal(first, hurtAlpha(0.35));
  for (let tick = 1; tick < 6; tick++) fxStep(fx, []);
  const fading = hurtAlpha(fx.hurt);
  assert.ok(fading < first);

  fxStep(fx, [hit]);
  assert.ok(hurtAlpha(fx.hurt) < fading);
  for (let tick = 6; tick < 10; tick++) fxStep(fx, []);
  assert.ok(hurtAlpha(fx.hurt) > 0);
  fxStep(fx, []);
  assert.equal(hurtAlpha(fx.hurt), 0);
  fxStep(fx, [hit]);
  assert.equal(hurtAlpha(fx.hurt), first);
});

test('fx: spark pool never grows past 300', () => {
  const fx = fxNew();
  const original = fx.sparks.slice();
  assert.equal(original.length, 300);
  assert.equal(new Set(original).size, 300);
  const event = kill('drone');
  fxStep(fx, Array.from({ length: 50 }, () => event));
  assert.ok(fx.sparks.every(s => s.life > 0));
  assert.equal(fx.nextSpark, 0);
  fxStep(fx, [{ ...kill(), pos: { x: 1000, y: 1000 } } as GameEvent]);
  assert.equal(fx.nextSpark, 6);
  assert.equal(fx.sparks.length, 300);
  for (const [i, spark] of fx.sparks.entries()) {
    assert.equal(spark, original[i]);
    assert.equal(spark.x > 900, i < 6);
  }
  setBlood(fx, false);
  assert.equal(fx.sparks.filter(s => s.life > 0).length, 294);
  for (let i = 0; i < 15; i++) fxStep(fx, []);
  const oldX = fx.sparks[0]!.x;
  assert.ok(fx.sparks.every(s => s.life <= 0));
  fxStep(fx, []);
  assert.equal(fx.sparks[0]!.x, oldX);
});

test('fx: level-up ring has 16 sparks', () => {
  const fx = fxNew();
  const position = { x: 60, y: 90 };
  fxStep(fx, [{ type: 'levelup', level: 2 }], position);
  const sparks = fx.sparks.filter(({ life }) => life > 0);
  assert.equal(sparks.length, 16);
  assert.ok(sparks.every(({ color }) => color === PAL.josh));
  assert.deepEqual(fx.decals, []);
  const turn = 2 * Math.PI;
  const angles = sparks.map(({ x, y }) => Math.atan2(y - position.y, x - position.x)).sort((a, b) => a - b);
  for (const [i, angle] of angles.entries()) {
    const next = i + 1 === angles.length ? angles[0]! + turn : angles[i + 1]!;
    assert.ok(Math.abs(next - angle - turn / 16) < 1e-8);
  }
  const withoutPosition = fxNew();
  fxStep(withoutPosition, [{ type: 'levelup', level: 2 }]);
  assert.ok(withoutPosition.sparks.every(({ life }) => life <= 0));
});

test('fx: shield fall bursts 24 sparks', () => {
  const shell = readFileSync('src/web/main.ts', 'utf8');
  assert.match(shell, /fxStep\(fx, world\.events[^;]+;\s*fxWatch\(fx, world\)/);
  const w = createWorld(missionById(10), 7, expectedLoadout(10));
  const fx = fxNew();
  const boss = w.enemies.find(({ kind }) => kind === 'boss');
  const bunkers = w.enemies.filter(({ kind }) => kind === 'bunker');
  assert.ok(boss && bunkers.length >= 2);
  const live = () => fx.sparks.filter(({ life }) => life > 0);

  fxWatch(fx, w);
  assert.equal(live().length, 0);
  bunkers[0]!.hp = 0;
  fxWatch(fx, w);
  assert.equal(live().length, 0);
  for (const bunker of bunkers) bunker.hp = 0;
  fxWatch(fx, w);
  const sparks = live();
  assert.equal(sparks.length, 24);
  assert.ok(sparks.every(({ x, y, color }) => color === '#555' && Math.abs(Math.hypot(x - boss.pos.x, y - boss.pos.y) - 13) < 1e-8));
  fxWatch(fx, w);
  assert.equal(live().length, 24);

  const noBoss = createWorld(missionById(3), 7, expectedLoadout(3));
  const silent = fxNew();
  fxWatch(silent, noBoss);
  noBoss.enemies = [];
  fxWatch(silent, noBoss);
  assert.ok(silent.sparks.every(({ life }) => life <= 0));
});

test('fx: all effect lists stay capped', () => {
  const fx = fxNew();
  const events = Array.from({ length: 1000 }, (_, i): GameEvent[] => {
    const pos = { x: i, y: 0 };
    return [
      { type: 'kill', kind: 'sipahi', pos },
      { type: 'boom', tag: 'shell', pos, r: 80 },
      { type: 'rail', side: 'us', a: pos, b: { x: i, y: 50 } },
    ];
  }).flat();
  fxStep(fx, events);

  assert.equal(fx.decals.length, 220);
  assert.equal(fx.sparks.filter(({ life }) => life > 0).length, 300);
  assert.equal(fx.booms.length, 60);
  assert.equal(fx.rails.length, 40);
  assert.deepEqual(fx.booms.map(({ x }) => x), Array.from({ length: 60 }, (_, i) => 940 + i));
  assert.deepEqual(fx.rails.map(({ a }) => a.x), Array.from({ length: 40 }, (_, i) => 960 + i));
});

test('fx: a quiet field has no effects', () => {
  const fx = fxNew();
  const pos = { x: 60, y: 90 };
  fxStep(fx, [
    kill(), { type: 'boom', tag: 'shell', pos, r: 80 },
    { type: 'rail', side: 'us', a: pos, b: { x: 100, y: 90 } }, { type: 'hurt', amount: 9 },
  ]);
  assert.equal(fx.decals.length, 1);
  assert.ok(fx.sparks.some(({ life }) => life > 0));
  assert.equal(fx.booms.length, 1);
  assert.equal(fx.rails.length, 1);
  assert.ok(fx.hurt > 0 && fx.shake > 0.5);

  for (let tick = 0; tick < Math.round(26 / DT); tick++) fxStep(fx, []);
  assert.equal(fx.decals.length, 0);
  assert.ok(fx.sparks.every(({ life }) => life <= 0));
  assert.equal(fx.booms.length, 0);
  assert.equal(fx.rails.length, 0);
  assert.equal(fx.hurt, 0);
  assert.ok(fx.shake < 0.5);
});

test('fx: effects never change the fingerprint', () => {
  const mission = missionById(10);
  const loadout = expectedLoadout(10);
  const duration = Math.round(90 / DT);
  function run(feedEffects: boolean): string {
    const w = createWorld(mission, 1999, loadout);
    const fx = fxNew();
    if (feedEffects) fxWatch(fx, w);
    while (w.tick < duration && (w.status === 'playing' || w.status === 'choosing')) {
      const before = w.tick;
      step(w, botInput(w));
      if (feedEffects && w.tick !== before) {
        fxStep(fx, w.events, w.p.pos, w.blasts);
        fxWatch(fx, w);
      }
    }
    assert.equal(w.tick, duration);
    return fingerprint(w);
  }
  assert.equal(run(true), run(false));
});

test('fx: live hits can be cloned and expire', () => {
  const world = createWorld(missionById(10), 1999, expectedLoadout(10));
  const fx = fxNew();
  fxWatch(fx, world);
  const enemy = world.enemies[0]!;
  enemy.hp--;
  world.tick++;
  fxWatch(fx, world);
  const snapshot = structuredClone(fx);
  assert.deepEqual(snapshot, fx);
  assert.equal(snapshot.enemyHits.get(enemy.id)?.tick, world.tick);
  world.tick++;
  world.enemies = [];
  fxWatch(fx, world);
  assert.equal(fx.enemyHits.size, 0);
  assert.ok(snapshot.enemyHits.size > 0);
});
