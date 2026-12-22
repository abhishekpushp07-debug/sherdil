import { mkdirSync, writeFileSync } from 'node:fs';
import { drawFlagScene } from '../src/render/flag.ts';
import { createCanvas, loadImage } from '@napi-rs/canvas';
import { uniformLook } from '../src/app/home.ts';
import { drawCards } from '../src/app/card-face.ts';
import { describe } from '../src/app/cards.ts';
import { PASSIVE_IDS, SAATHI_ORDER, SAATHI_SLOTS, VIEW } from '../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../src/core/data/missions.ts';
import { LANG_NAMES, tr } from '../src/core/data/strings.ts';
import { applyChoice } from '../src/core/levelup.ts';
import { createWorld, step } from '../src/core/sim.ts';
import type { World } from '../src/core/types.ts';
import { BAND, drawSoldier, gearOf, PAL, drawObstacle, drawPickup, drawWorld, fxNew, fxStep } from '../src/render/draw.ts';
import { DEFAULT_COMFORT } from '../src/render/comfort.ts';
import { box, text, type Ctx } from '../src/render/primitives.ts';

function passiveCards(world: World) {
  for (const id of PASSIVE_IDS) applyChoice(world, { kind: 'passive', id, toLevel: 1 });
  return PASSIVE_IDS.map(id => describe({ kind: 'passive', id, toLevel: 2 }, world));
}

function squadLevelCards(world: World) {
  applyChoice(world, { kind: 'saathi', add: 'gunner', toLevel: 1 });
  applyChoice(world, { kind: 'saathi', add: null, toLevel: 2 });
  return [
    describe({ kind: 'saathi', add: 'rifle', toLevel: 1 }, world),
    describe({ kind: 'saathi', add: null, toLevel: 3 }, world),
  ];
}

if (process.argv[2] === 'cover' || process.argv[2] === 'cover-circles') {
  const canvas = createCanvas(936, 320);
  const c = canvas.getContext('2d') as unknown as Ctx;
  for (const top of [0, 160]) {
    box(c, 0, top, 936, 160, top ? PAL.voidBlue : PAL.snow);
    (['rock', 'sandbag', 'post', 'truck', 'wire', 'ice'] as const).forEach((kind, i) => {
      const x = 78 + i * 156, y = top + 78;
      drawObstacle(c, kind, x, y, 55);
      if (process.argv[2] === 'cover-circles') {
        c.beginPath(); c.arc(x, y, 55, 0, Math.PI * 2);
        c.strokeStyle = PAL.red; c.lineWidth = 1.5; c.stroke();
      }
    });
  }
  mkdirSync('out', { recursive: true });
  writeFileSync('out/peek.png', canvas.toBuffer('image/png'));
  process.exit(0);
}

if (process.argv[2] === 'uniforms') {
  const canvas = createCanvas(660, 236);
  const c = canvas.getContext('2d') as unknown as Ctx;
  box(c, 0, 0, 660, 236, PAL.snow);
  ['jungle', 'snow', 'desert'].forEach((id, i) => {
    c.save();
    c.translate(108 + 220 * i, 132);
    c.scale(5, 5);
    drawSoldier(c, 0, 0, -Math.PI / 2, null, false, uniformLook(id));
    c.restore();
  });
  mkdirSync('out', { recursive: true });
  writeFileSync('out/peek.png', canvas.toBuffer('image/png'));
  process.exit(0);
}

if (process.argv[2] === 'squad') {
  const canvas = createCanvas(720, 400);
  const c = canvas.getContext('2d') as unknown as Ctx;
  box(c, 0, 0, 720, 400, PAL.snow);
  c.translate(360, 160);
  c.scale(4, 4);
  drawSoldier(c, 0, 0, -Math.PI / 2, null, false);
  SAATHI_ORDER.forEach((kind, i) => {
    const { x, y } = SAATHI_SLOTS[i]!;
    drawSoldier(c, x, y, -Math.PI / 2, BAND[kind], false);
  });
  mkdirSync('out', { recursive: true });
  writeFileSync('out/peek.png', canvas.toBuffer('image/png'));
  process.exit(0);
}

if (process.argv[2] === 'gear') {
  const canvas = createCanvas(880, 236);
  const c = canvas.getContext('2d') as unknown as Ctx;
  box(c, 0, 0, 880, 236, '#d9e2ea');
  for (let i = 0; i < 4; i++) {
    const gear = gearOf({ passives: { jacket: i & 1, helmet: i >> 1, dawai: 0 } });
    c.save();
    c.translate(108 + 220 * i, 132);
    c.scale(5, 5);
    drawSoldier(c, 0, 0, -Math.PI / 2, null, false, undefined, gear);
    c.restore();
  }
  mkdirSync('out', { recursive: true });
  writeFileSync('out/peek.png', canvas.toBuffer('image/png'));
  process.exit(0);
}
const [mode, first, second] = process.argv.slice(2);
if (mode === 'bighud') {
  const variants = [0, 1, 2] as const;
  const gap = 12, labelHeight = 44;
  const canvas = createCanvas(variants.length * VIEW.w + (variants.length - 1) * gap, VIEW.h + labelHeight);
  const c = canvas.getContext('2d') as unknown as Ctx;
  const world = createWorld(missionById(2), 71, expectedLoadout(2));
  Object.assign(world.p, { gussa: 8, goli: 7, reveal: 10, tiranga: 4 });
  Object.assign(world.p.weapons, { insas: 3, lmg: 2, grenade: 1, bayonet: 2 });
  const fx = fxNew(false);
  fx.radio = { key: 'm2.start', age: 0 };
  box(c, 0, 0, canvas.width, canvas.height, '#112531');
  for (const lang of variants) {
    const x = lang * (VIEW.w + gap);
    text(c, LANG_NAMES[lang], x + VIEW.w / 2, labelHeight / 2, 23, '#f3d7a7', 'center', true);
    c.save();
    c.translate(x, labelHeight);
    c.beginPath();
    c.rect(0, 0, VIEW.w, VIEW.h);
    c.clip();
    drawWorld(c, world, fx, tr(lang), null, true, undefined, { ...DEFAULT_COMFORT, bigText: true });
    c.restore();
  }
  mkdirSync('out', { recursive: true });
  writeFileSync('out/peek.png', canvas.toBuffer('image/png'));
  console.log('out/peek.png · Large HUD in three languages');
  process.exit(0);
}
if (mode === 'flag-scene') {
  const t = Number(first ?? '0');
  if (!Number.isFinite(t) || t < 0) throw new Error('Expected seconds on the summit');
  const scene = createCanvas(VIEW.w, VIEW.h);
  const [ridge, climb] = await Promise.all(['ridge', 'climb'].map(name => loadImage('art/valley/' + name + '.webp')));
  drawFlagScene(scene.getContext('2d') as unknown as Ctx, t, {
    ridge: ridge as unknown as HTMLImageElement, climb: climb as unknown as HTMLImageElement,
  });
  mkdirSync('out', { recursive: true });
  writeFileSync('out/peek.png', scene.toBuffer('image/png'));
  process.exit(0);
}
const languageFirst = first === '0' || first === '1' || first === '2';
const lang = Number((languageFirst ? first : second) ?? 2);
const variant = languageFirst ? second : first;
const kind = SAATHI_ORDER.find(id => id === variant);
if ((mode !== 'passive-cards' && mode !== 'squad-cards' && mode !== 'timers' && mode !== 'burst' && mode !== 'plane' && mode !== 'arrows' && mode !== 'crates')
  || (lang !== 0 && lang !== 1 && lang !== 2)
  || (variant !== undefined && (mode !== 'squad-cards' || (variant !== 'level' && kind === undefined)))) {
  throw new Error('Usage: node tools/peek.ts <gear|uniforms|squad|passive-cards|squad-cards|timers|burst|plane|arrows|crates|bighud> [0|1|2] [level|rifle|marksman|gunner|medic]');
}
const world = createWorld(missionById(1), 9, expectedLoadout(1));
const canvas = createCanvas(VIEW.w, VIEW.h);
const c = canvas.getContext('2d') as unknown as Ctx;
if (mode === 'crates') {
  const names = tr(lang);
  const supplies = ['gussa', 'goli', 'roshni', 'tiranga', 'hawai', 'dawai'] as const;
  for (const top of [0, 640]) {
    box(c, 0, top, VIEW.w, 640, top ? '#132133' : PAL.snow);
    supplies.forEach((id, i) => {
      const x = 120 + 240 * (i % 3), y = top + 130 + 302 * Math.floor(i / 3);
      c.save(); c.translate(x, y); c.scale(3, 3);
      drawPickup(c, id, 0, 0, 0);
      c.restore();
      text(c, names('power.' + id), x, y + 99, 24, top ? PAL.white : PAL.ink, 'center', true);
    });
  }
} else if (mode === 'timers' || mode === 'burst' || mode === 'plane' || mode === 'arrows') {
  const fx = fxNew();
  if (mode === 'arrows') {
    world.pickups = [
      { kind: 'hawai', pos: { x: 120, y: 550 }, value: 0 },
      { kind: 'goli', pos: { x: 1320, y: 995 }, value: 0 },
      { kind: 'dawai', pos: { x: 775, y: 1735 }, value: 0 },
    ];
  } else if (mode === 'timers') {
    Object.assign(world.p, { gussa: 7.2, goli: 1.5, reveal: 10, tiranga: 4.4 });
    world.tick = 9;
  } else if (mode === 'burst') {
    fxStep(fx, [{ type: 'pickup', kind: 'gussa' }], world.p.pos);
    for (let tick = 0; tick < 5; tick++) fxStep(fx, []);
  } else {
    world.p.pos.y = 660;
    world.pickups.push({ kind: 'hawai', pos: { ...world.p.pos }, value: 0 });
    for (let tick = 0; tick <= 15; tick++) {
      step(world, { mx: 0, my: 0, pick: -1 });
      fxStep(fx, world.events, world.p.pos, world.blasts);
    }
  }
  drawWorld(c, world, fx, tr(lang));
} else {
  const kinds = kind ? [kind] : SAATHI_ORDER.filter(id => id !== 'marksman');
  const views = mode === 'passive-cards' ? passiveCards(world)
    : variant === 'level' ? squadLevelCards(world)
      : kinds.map(add => describe({ kind: 'saathi', add, toLevel: 1 }, world));
  box(c, 0, 0, VIEW.w, VIEW.h, '#38505b');
  drawCards(c, views, tr(lang));
}
mkdirSync('out', { recursive: true });
writeFileSync('out/peek.png', canvas.toBuffer('image/png'));
