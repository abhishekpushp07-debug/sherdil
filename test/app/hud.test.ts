import { readFileSync } from 'node:fs';
import { clock, missionClock } from '../../src/render/status.ts';
import { crateTargets, edgeArrow, bossView, PAUSE_BOX, hudHit, healthView, pulseAlpha, joshFraction, hudClock, killsText, powerRows } from '../../src/render/hud.ts';
import { crateBob, planePos, tintAlpha } from '../../src/render/hudmath.ts';
import assert from 'node:assert/strict';
import test from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { createControls, movement, moveStick, setMovementKey, startStick, type Controls } from '../../src/app/controls.ts';
import { vision } from '../../src/core/combat.ts';
import { DT, VIEW } from '../../src/core/data/arsenal.ts';
import { ENDLESS, expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { tr } from '../../src/core/data/strings.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { drawWorld, fxNew, fxStep, hud, type Ctx } from '../../src/render/draw.ts';

function input(controls: Controls) {
  const { x, y } = movement(controls);
  return { mx: x, my: y, pick: -1 };
}

test('hud: buff list', () => {
  const rows = powerRows({ gussa: 5, goli: 0, reveal: 0, tiranga: 12 });
  assert.deepEqual(rows.map(({ key, seconds, share }) => [key, seconds, share]), [['gussa', 5, 0.5], ['tiranga', 12, 1]]);
  const roshni = powerRows({ gussa: 0, goli: -0.1, reveal: 6.2, tiranga: 0 })[0];
  assert.equal(roshni?.key, 'roshni');
  assert.equal(roshni?.seconds, 7);
  assert.equal(roshni?.share, 6.2 / 12);
});

test('hud: plane path', () => {
  const center = { x: 700, y: 940 };
  assert.deepEqual(planePos(center, 0, 0), { x: 100, y: 940 });
  assert.deepEqual(planePos(center, 0, 0.5), center);
  assert.deepEqual(planePos(center, 0, 1), { x: 1300, y: 940 });
  const south = planePos(center, Math.PI / 2, 0.75);
  assert.ok(south && Math.abs(south.x - center.x) < 1e-9);
  assert.equal(south.y, 1240);
  assert.equal(planePos(center, 0, 1.01), null);
});

test('HUD keeps its labels shaded over snow and fades back into the field', () => {
  const c = createCanvas(VIEW.w, VIEW.h).getContext('2d') as unknown as Ctx;
  const world = createWorld(missionById(1), 42, expectedLoadout(1));
  c.fillStyle = '#fff';
  c.fillRect(0, 0, VIEW.w, VIEW.h);
  hud(c, world, fxNew(), tr(2), null);

  const background = (y: number) => c.getImageData(282, y, 1, 1).data[1] ?? NaN;
  assert.ok(background(28) <= 65, 'vital signs and clock stay shaded');
  assert.ok(background(143) <= 65, 'shade extends beyond the objective baseline');
  assert.ok(background(168) > 115 && background(168) < 205, 'scrim fades below the objective');
  assert.equal(background(184), 255, 'field is clear at the locator');
});

test('repeated HUD draws preserve the live world, RNG, effects, controls and next step', () => {
  const c = createCanvas(VIEW.w, VIEW.h).getContext('2d') as unknown as Ctx;
  const L = tr(2);
  // Destroy, hold, climb, night delivery, blizzard rescue, survival, boss and Endless.
  for (const id of [3, 6, 9, 12, 14, 18, 20, ENDLESS.id]) {
    const world = createWorld(missionById(id), 42, expectedLoadout(id));
    const fx = fxNew();
    const keys = setMovementKey(createControls(), 'w', true);
    const controls = moveStick(startStick(keys, 7, { x: 120, y: 960 }), 7, { x: 145, y: 915 });
    for (let tick = 0; tick < 1 / DT; tick++) {
      step(world, input(controls));
      fxStep(fx, world.events);
    }
    const label = world.m.name;
    assert.equal(world.status, 'playing', label);
    assert.ok(fx.radio, label);
    if (id === 12 || id === 14) assert.ok(vision(world) < VIEW.w, label);

    const undrawn = structuredClone({ world, fx, controls });
    for (let frame = 0; frame < 2; frame++) {
      drawWorld(c, world, fx, L, controls.stick);
      assert.deepEqual(world.rng, undrawn.world.rng, label);
      assert.deepEqual({ world, fx, controls }, undrawn, label);
    }
    step(world, input(controls));
    step(undrawn.world, input(undrawn.controls));
    assert.deepEqual(world, undrawn.world, label);
  }
});

test('hud: health colour changes under 30 percent', () => {
  for (const hp of [100, 30, 29, 0]) {
    assert.deepEqual(healthView(hp, 100), { fill: hp / 100, low: hp < 30, numbers: `${hp} / 100` });
  }
  assert.equal(healthView(-1, 100).fill, 0);
  assert.equal(healthView(90, 75).fill, 1);
  assert.equal(healthView(29.8, 100).low, true);
});

test('hud: pulse only when low', () => {
  for (let tick = 0; tick < 30; tick++) {
    assert.equal(pulseAlpha(false, tick), 1);
    const a = pulseAlpha(true, tick);
    assert.ok(a >= 0.55 && a <= 1);
    assert.equal(pulseAlpha(true, tick + 15), a);
  }
  assert.equal(pulseAlpha(true, 0), 1);
  assert.ok(pulseAlpha(true, 7) < 0.56);
});

test('hud: josh bar fraction is capped', () => {
  assert.equal(joshFraction(-1, 1), 0);
  assert.equal(joshFraction(3, 1), 0.5);
  assert.equal(joshFraction(9, 2), 0.9);
  assert.equal(joshFraction(10, 2), 1);
  assert.equal(joshFraction(99, 2), 1);
});

test('hud: clock counts down or up by kind', () => {
  const remain = missionById(1).objective;
  assert.deepEqual([0, 59.9, 61, 179.6, 183].map(t => hudClock(remain, t)), ['3:00', '2:01', '1:59', '0:01', '0:00']);
  assert.equal(hudClock(missionById(6).objective, 0.4), '3:30');
  assert.equal(hudClock(missionById(6).objective, 250), '0:00');
  assert.deepEqual([0, 59.9, 61].map(t => hudClock(missionById(2).objective, t)), ['0:00', '0:59', '1:01']);
  assert.equal(hudClock(ENDLESS.objective, 61), '1:01');
});

test('hud: kills text uses the language', () => {
  assert.equal(killsText(0, tr(0)), 'Dher 0');
  assert.equal(killsText(1234, tr(0)), 'Dher 1234');
  assert.equal(killsText(0, tr(2)), 'Kills 0');
  assert.equal(killsText(1234, tr(2)), 'Kills 1234');
});

test('hud: pause and gameplay clocks agree at tick boundaries', () => {
  for (const mission of [missionById(1), missionById(2), missionById(6), ENDLESS]) {
    const world = createWorld(mission, 41, expectedLoadout(1));
    for (const tick of [0, 1, 29, 30, 1799, 1800, 5399, 5400, 6301]) {
      world.tick = tick;
      assert.equal(hudClock(world.m.objective, tick * DT), clock(missionClock(world).seconds));
    }
  }
});

test('hud: pause box is a button', () => {
  const { x, y, w, h } = PAUSE_BOX;
  assert.equal(hudHit(x, y), 'pause');
  assert.equal(hudHit(x + w, y + h), 'pause');
  assert.equal(hudHit(x - 1, y + h / 2), null);
  assert.equal(hudHit(x + w / 2, y + h + 1), null);
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  const input = main.slice(main.indexOf('watchPointers(canvas'));
  assert.match(input, /hudHit\(x, y\).*'pause'/);
  assert.ok(input.indexOf('hudHit(') < input.indexOf('stickEvent('));
});

test('hud: boss bar only with a boss', () => {
  const world = createWorld(missionById(10), 8, expectedLoadout(10));
  assert.equal(bossView(createWorld(missionById(1), 8, expectedLoadout(1))), null);
  const commander = world.enemies.find(e => e.kind === 'boss');
  assert.ok(commander);
  assert.equal(bossView(world), 1);
  commander.hp = commander.maxHp / 4;
  assert.equal(bossView(world), 0.25);
  commander.hp = 0;
  assert.equal(bossView(world), null);
});

test('hud: no written words in the HUD file', () => {
  const modules = ['hud', 'field-header', 'field-panels', 'field-goals', 'field-objective', 'hud-edge', 'field-cue'];
  for (const module of modules) {
    const source = readFileSync(new URL('../../src/render/' + module + '.ts', import.meta.url), 'utf8');
    for (const direct of source.matchAll(/\b(?:text|label)\(c,\s*(['"])(.*?)\1/g)) {
      assert.doesNotMatch(direct[2]!, /\p{L}/u, module);
    }
    for (const key of source.matchAll(/\b(?:t|lang)\('([\w.]+)'\)/g)) {
      for (const language of [0, 1, 2] as const) assert.notEqual(tr(language)(key[1]!), key[1]);
    }
  }
});

test('hud: flare tint', () => {
  assert.deepEqual([-1, 0, 1, 2, 10].map(tintAlpha), [0, 0, 0.06, 0.12, 0.12]);
  assert.match(readFileSync('src/render/draw.ts', 'utf8'), /tintAlpha\(Math.max\(w.goal.flare, p.reveal\)\)/);
});

test('hud: crate bob', () => {
  const low = crateBob(0, 0);
  const high = crateBob(Math.PI / 4, 0);
  assert.ok(low.lift < high.lift && low.radius > high.radius);
  for (let tick = 0; tick < 180; tick++) {
    const { lift, radius } = crateBob(tick * DT, 51);
    assert.ok(lift >= 0 && lift <= 4 && radius >= 11 && radius <= 15);
  }
  assert.match(readFileSync('src/render/draw.ts', 'utf8'), /crateBob\(t, x\)/);
});

test('hud: edge arrow for a crate', () => {
  const camera = { x: 182, y: 315 };
  const cue = (x: number, y: number) => edgeArrow({ x: x - camera.x, y: y - camera.y });
  assert.equal(cue(542, 955), null);
  for (const arrow of [cue(1050, 970), cue(537, 1730)]) {
    assert.ok(arrow && arrow.x >= 30 && arrow.x <= 690 && arrow.y >= 180 && arrow.y <= 1070);
  }
});

test('hud: arrow targets', () => {
  const kinds = ['josh', 'dawai', 'goli', 'gussa', 'gussa', 'gussa', 'roshni'] as const;
  const items = kinds.map((kind, i) => ({ kind, pos: { x: [20, 10, 50, 100, 12, 31, 21][i]!, y: 10 }, value: i === 6 ? -1 : 0 }));
  const before = structuredClone(items);
  assert.deepEqual(crateTargets(items, { x: 20, y: 10 }), [items[4], items[1], items[5], items[2]]);
  assert.deepEqual(items, before);
});

test('hud: one Commander health label survives the shield transition in every language', () => {
  const ctx = createCanvas(VIEW.w, VIEW.h).getContext('2d') as unknown as Ctx;
  const seen: string[] = [];
  const paint = ctx.fillText.bind(ctx);
  ctx.fillText = (s, x, y) => { seen.push(s); paint(s, x, y); };
  for (const id of [10, 20]) for (const lang of [0, 1, 2] as const) {
    const t = tr(lang);
    const w = createWorld(missionById(id), 1999, expectedLoadout(id));
    const boss = w.enemies.find(e => e.kind === 'boss')!;
    for (const shield of [true, false]) {
      if (!shield) {
        for (const e of w.enemies) if (e.kind === 'bunker') e.hp = 0;
        boss.hp = boss.maxHp / 4;
      }
      for (const power of [0, 4]) {
        w.p.gussa = power;
        seen.length = 0;
        hud(ctx, w, fxNew(), t, null);
        assert.equal(seen.filter(value => value.includes(t('hud.boss'))).length, 1);
        assert.equal(seen.filter(value => value.endsWith(shield ? '100%' : '25%')).length, 1);
        assert.ok(seen.includes(t(shield ? 'hud.shield' : 'hud.exposed')));
      }
    }
  }
});
