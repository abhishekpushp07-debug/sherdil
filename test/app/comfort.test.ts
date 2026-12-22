import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { tr } from '../../src/core/data/strings.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import { blend, blinkOn, contrast, DEFAULT_COMFORT, HUD_PAIRS, mirrorX, pauseBoxes, shakeOffset } from '../../src/render/comfort.ts';
import { drawWorld, fxNew, PAL } from '../../src/render/draw.ts';
import { drawHud, hudHit, hudSize } from '../../src/render/hud.ts';
import { screenCue } from '../../src/render/navigation.ts';
import { fakeCanvas } from './fake-canvas.ts';

test('comfort: defaults change nothing', () => {
  assert.deepEqual(DEFAULT_COMFORT, {
    lessShake: false, bigText: false, leftPause: false, holdSkip: 'normal', numbers: 'latin',
  });
});

test('comfort: enemy circle is dashed and fill grows', () => {
  const world = createWorld(missionById(1), 71, expectedLoadout(1));
  const fx = fxNew(false);
  const { c, marks } = fakeCanvas();
  world.blasts = [
    { side: 'them', pos: { x: 620, y: 840 }, r: 80, damage: 10, fuse: 2, total: 2, tag: 'shell' },
    { side: 'us', pos: { x: 780, y: 820 }, r: 60, damage: 10, fuse: 1, total: 2, tag: 'grenade' },
  ];
  const enemy = world.blasts[0]!;
  for (const [left, radii] of [[2, []], [1, [40]], [0, [80]]] as const) {
    enemy.fuse = left;
    marks.length = 0;
    drawWorld(c, world, fx, key => key, null, false);
    const border = marks.find(mark => mark.mode === 'stroke' && mark.colour === PAL.warn);
    assert.ok(border?.dash.length);
    const backing = marks.find(mark => mark.mode === 'stroke' && mark.colour === PAL.ink
      && mark.path.some(shape => shape.kind === 'arc' && shape.r === enemy.r));
    assert.deepEqual(backing?.dash, border.dash);
    const ownBorder = marks.find(mark => mark.mode === 'stroke' && mark.colour === PAL.ours);
    assert.deepEqual(ownBorder?.dash, []);
    const fills = marks.filter(mark => mark.mode === 'fill' && mark.colour?.startsWith('rgba(214,48,49,'))
      .flatMap(mark => mark.path.filter(shape => shape.kind === 'arc').map(shape => shape.r));
    assert.deepEqual(fills, radii);
    assert.deepEqual(c.getLineDash(), []);
  }
});

test('comfort: aim line is dashed and thickens', () => {
  const world = createWorld(missionById(1), 71, expectedLoadout(1));
  const fx = fxNew(false);
  const { c, marks } = fakeCanvas();
  const sniper = spawn(world, 'sniper', { x: world.p.pos.x, y: world.p.pos.y - 180 }, 0, false);
  sniper.aimAt = { ...world.p.pos };
  const { attack } = ENEMIES.sniper;
  assert.equal(attack.kind, 'snipe');

  for (const [left, width] of [[attack.aim, 2], [attack.aim / 2, 3.5], [0, 5]] as const) {
    sniper.aimT = left;
    marks.length = 0;
    drawWorld(c, world, fx, key => key, null, false);
    const aim = marks.find(mark => mark.mode === 'stroke' && mark.colour === 'rgba(214,48,49,0.75)');
    assert.ok(aim);
    assert.ok(aim.dash.length);
    assert.equal(aim.width, width);
    const ray = aim.path[0];
    assert.ok(ray?.kind === 'line');
    assert.ok(Math.abs(Math.hypot(ray.to[0] - ray.from[0], ray.to[1] - ray.from[1]) - attack.range) < 1e-8);
    assert.ok(marks.slice(marks.indexOf(aim) + 1).some(mark => mark.mode === 'stroke' && mark.dash.length === 0));
  }
});

test('comfort: less shake cuts movement', () => {
  for (const strength of [0, 4, 5, 9]) {
    assert.equal(shakeOffset(strength, true), 0);
    assert.equal(shakeOffset(strength, false), strength);
  }
});

test('comfort: drawWorld accepts comfort', () => {
  const world = createWorld(missionById(1), 71, expectedLoadout(1));
  const fx = fxNew(false);
  const { c, marks } = fakeCanvas();
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /drawWorld\(c, world, fx, L, null, true, missionLook, save\.comfort\)/);
  fx.shake = 9;
  drawWorld(c, world, fx, key => key, null, false);
  assert.ok(marks[0] && !marks[0].transform.isIdentity);

  const calm = { ...DEFAULT_COMFORT, lessShake: true };
  marks.length = 0;
  drawWorld(c, world, fx, key => key, null, false, undefined, calm);
  assert.ok(marks[0]?.transform.isIdentity);
  const previous = c.getImageData(50, 50, 1, 1).data;
  fx.hurt = 0.35;
  drawWorld(c, world, fx, key => key, null, false, undefined, calm);
  const hurt = c.getImageData(50, 50, 1, 1).data;
  assert.ok(hurt[0]! - hurt[1]! > previous[0]! - previous[1]!);
});

test('comfort: contrast black on white is 21', () => {
  assert.equal(contrast('#000000', '#ffffff'), 21);
  assert.equal(contrast('#fff', '#000'), 21);
  assert.equal(contrast('#fff', '#ffffff'), 1);
  assert.equal(contrast('#347850', '#eac366'), contrast('#eac366', '#347850'));
  assert.equal(blend('#000', 0.5, '#fff'), '#808080');
  assert.equal(blend('#cf5731', 0, '#e7eef1'), '#e7eef1');
  assert.equal(blend('#cf5731', 1, '#e7eef1'), '#cf5731');
  assert.ok(Math.abs(contrast('#777777', '#ffffff') - 4.4781) < 0.0001);
});

test('comfort: every HUD pair has a ratio', () => {
  assert.equal(new Set(HUD_PAIRS.map(pair => pair.label)).size, 16);
  for (const { label, front, back } of HUD_PAIRS) {
    const ratio = contrast(front, back);
    assert.ok(ratio >= 1 && ratio <= 21, label);
  }
});

test('comfort: HUD pairs reach 4.5', () => {
  for (const { label, front, back } of HUD_PAIRS) assert.ok(contrast(front, back) >= 4.5, label);

  const listed = new Set<string>(HUD_PAIRS.map(pair => pair.front));
  const used = new Set<string>();
  const { c } = fakeCanvas();
  c.fillText = (label, x, y) => {
    const front = c.fillStyle;
    assert.ok(typeof front === 'string');
    assert.ok(listed.has(front), `Unlisted HUD ink ${front} for ${label}`);
    used.add(front);
    const pixel = c.getImageData(x, y, 1, 1).data.slice(0, 3);
    const back = '#' + [...pixel].map(channel => channel.toString(16).padStart(2, '0')).join('');
    assert.ok(contrast(front, back) >= 4.5, `Low contrast for ${label} on ${back}`);
  };
  for (const id of [1, 6, 10]) {
    const world = createWorld(missionById(id), 71, expectedLoadout(id));
    const fx = fxNew(false);
    if (id === 6) {
      world.goal.outside = 1;
      Object.assign(world.p, { hp: 10, gussa: 2, goli: 3, reveal: 4, tiranga: 5 });
      fx.radio = { key: 'm1.start', age: 0 };
    }
    c.fillStyle = '#ffffff';
    c.fillRect(0, 0, 720, 1280);
    drawHud(c, world, fx, tr(2), 956);
  }
  assert.deepEqual(used, listed);
});

test('comfort: blink stays under 3 per second', () => {
  for (const fps of [30, 60, 144]) {
    let changes = 0, before = blinkOn(0);
    for (let frame = 1; frame <= 10 * fps; frame++) {
      const on = blinkOn(frame / fps);
      if (on !== before) changes++;
      before = on;
    }
    assert.equal(changes, 40);
  }
  const renderer = readFileSync(new URL('../../src/render/draw.ts', import.meta.url), 'utf8');
  assert.match(renderer, /w\.goal\.outside > 0 && blinkOn\(t\)/);
});

test('comfort: big text is 1.15 times', () => {
  assert.equal(hudSize(20, true), 23);
  assert.equal(hudSize(20, false), 20);
  const world = createWorld(missionById(10), 71, expectedLoadout(10));
  Object.assign(world.p, { hp: 20, gussa: 2, goli: 3, reveal: 4, tiranga: 5 });
  const fx = fxNew(false);
  fx.radio = { key: 'test.radio', age: 0 };
  const lang = (key: string) => key === fx.radio?.key ? 'Short call' : tr(2)(key);
  const { c } = fakeCanvas();
  const sizes: { label: string; px: number }[] = [];
  c.fillText = label => sizes.push({ label, px: Number(c.font.match(/(\d+(?:\.\d+)?)px/)?.[1]) });
  drawHud(c, world, fx, lang, 956);
  const original = sizes.splice(0);
  assert.ok(original.length >= 18);
  drawHud(c, world, fx, lang, 956, { ...DEFAULT_COMFORT, bigText: true });
  assert.deepEqual(sizes, original.map(({ label, px }) => ({ label, px: hudSize(px, true) })));
});

test('comfort: left pause mirrors the box', () => {
  const right = pauseBoxes(false), left = pauseBoxes(true);
  assert.deepEqual(right.pause, { x: 604, y: 8, w: 102, h: 90 });
  assert.deepEqual(left.pause, { ...right.pause, x: 14 });
  assert.deepEqual(right.timers, { x: 491, y: 179, w: 218, h: 50 });
  assert.deepEqual(left.timers, { ...right.timers, x: 11 });
  for (const { x, w } of [right.pause, right.timers]) {
    assert.equal(mirrorX(mirrorX(x, w, true), w, true), x);
    assert.equal(mirrorX(x, w, false), x);
  }
});

test('comfort: a left touch pauses when mirrored', () => {
  const { pause, timers } = pauseBoxes(true);
  const right = pauseBoxes(false);
  assert.equal(hudHit(pause.x + 10, pause.y + 10, true), 'pause');
  assert.equal(hudHit(right.pause.x + 10, right.pause.y + 10, true), null);
  assert.equal(hudHit(pause.x + 10, pause.y + 10), null);
  assert.equal(hudHit(right.pause.x + 10, right.pause.y + 10), 'pause');

  const world = createWorld(missionById(10), 71, expectedLoadout(10));
  world.p.gussa = 5;
  const { c, marks } = fakeCanvas();
  drawHud(c, world, fxNew(false), tr(2), null, { ...DEFAULT_COMFORT, leftPause: true });
  const contains = (target: { x: number; y: number; w: number; h: number }) =>
    marks.some(mark => mark.mode === 'fill' && mark.path.some(shape => shape.kind === 'box'
      && shape.x === target.x && shape.y === target.y && shape.w === target.w && shape.h === target.h));
  assert.ok(contains(pause) && contains(timers));
  assert.ok(!contains(right.pause) && !contains(right.timers));
  assert.ok(marks.some(mark => mark.mode === 'fill' && mark.path.some(shape =>
    shape.kind === 'box' && shape.w === 253 && shape.y === 43 && shape.x + mark.transform.e >= pause.x + pause.w)));

  const cue = screenCue(world, { x: 0, y: 0 }, { x: 360, y: 340 }, { x: -250, y: 340 }, null, Infinity, true);
  assert.ok(cue && cue.x > timers.x + timers.w);
});

test('comfort: HUD kills use hindi digits alongside health, clock, counters and radio text', () => {
  const world = createWorld(missionById(1), 71, expectedLoadout(1));
  world.stats.kills = 1234;
  Object.assign(world.p, { hp: 87, reveal: 6, xp: 4 });
  const before = JSON.stringify(world);
  const { c } = fakeCanvas();
  const seen: string[] = [];
  c.fillText = label => { seen.push(label); };
  const fx = fxNew(false);
  fx.radio = { key: 'test.transmission', age: 0 };
  const t = (key: string) => key === fx.radio?.key ? 'Ridge 29' : tr(2)(key);
  drawHud(c, world, fx, t, 956, { ...DEFAULT_COMFORT, bigText: true, leftPause: true, numbers: 'hindi' });
  for (const expected of ['१,२३४','८७ / १००','३:००','६','Ridge २९']) assert.ok(seen.includes(expected), expected + ' in ' + seen);
  assert.doesNotMatch(seen.join(''), /[0-9]/);
  assert.equal(JSON.stringify(world),before);
  seen.length = 0;
  drawHud(c, world, fx, t, 956);
  assert.ok(seen.includes('3:00') && seen.includes('87 / 100'));
  assert.doesNotMatch(seen.join(''), /[०-९]/);
});

test('comfort: the 3D locator clears mirrored timers and keeps east on the right', async () => {
  const { overlay } = await import('../../src/render/valley/overlay.ts');
  const { valleyCamera, follow } = await import('../../src/render/valley/camera.ts');
  const world = createWorld(missionById(1), 5, expectedLoadout(1));
  world.p.gussa = 3;
  spawn(world,'sipahi',{ x: world.p.pos.x + 130, y: world.p.pos.y },0,false);
  const camera = valleyCamera();
  for (const close of [false,true]) for (const leftPause of [false,true]) {
    follow(camera,world.p.pos,Infinity,close);
    const { c } = fakeCanvas();
    const arcs: number[][] = [];
    const arc = c.arc.bind(c);
    c.arc = (x, y, r, a, b, ccw) => { arcs.push([x, y, r]); arc(x,y,r,a,b,ccw); };
    overlay(c,camera,world,fxNew(false),tr(2),null,{ ...DEFAULT_COMFORT, leftPause });
    const center = leftPause ? 643 : 77;
    const timer = pauseBoxes(leftPause).timers;
    assert.ok(center+58 < timer.x || center-58 > timer.x+timer.w);
    assert.ok(arcs.some(([x,y,r]) => x === center && y === 242 && r === 58));
    assert.ok(arcs.some(([x,y,r]) => x! > center && x! < center+54 && y === 242 && r === 4));
  }
});
