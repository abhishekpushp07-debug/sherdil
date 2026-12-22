import { mkdirSync, writeFileSync } from 'node:fs';
import { createCanvas } from '@napi-rs/canvas';
import { BAND, drawSoldier, gearOf, PAL } from '../src/render/draw.ts';
import { uniformLook } from '../src/app/home.ts';
import { drawCards } from '../src/app/card-face.ts';
import { describe } from '../src/app/cards.ts';
import { PASSIVE_IDS, SAATHI_ORDER, SAATHI_SLOTS, VIEW } from '../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../src/core/data/missions.ts';
import { tr } from '../src/core/data/strings.ts';
import { applyChoice } from '../src/core/levelup.ts';
import { createWorld } from '../src/core/sim.ts';
import type { World } from '../src/core/types.ts';
import { box, type Ctx } from '../src/render/primitives.ts';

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
const mode = process.argv[2];
const option = process.argv[3];
const variant = mode === 'squad-cards' && (option === 'medic' || option === 'level') ? option : null;
const lang = Number(process.argv[variant ? 4 : 3] ?? 2);
if ((mode !== 'passive-cards' && mode !== 'squad-cards') || (lang !== 0 && lang !== 1 && lang !== 2)) {
  throw new Error('Usage: node tools/peek.ts gear, squad, uniforms, passive-cards [0|1|2] or squad-cards [medic|level] [0|1|2]');
}
const world = createWorld(missionById(1), 9, expectedLoadout(1));
const kinds = variant === 'medic' ? ['medic'] as const : SAATHI_ORDER.filter(kind => kind !== 'medic');
const views = mode === 'passive-cards' ? passiveCards(world)
  : variant === 'level' ? squadLevelCards(world)
    : kinds.map(add => describe({ kind: 'saathi', add, toLevel: 1 }, world));
const canvas = createCanvas(VIEW.w, VIEW.h);
const c = canvas.getContext('2d') as unknown as Ctx;
box(c, 0, 0, VIEW.w, VIEW.h, '#38505b');
drawCards(c, views, tr(lang));
mkdirSync('out', { recursive: true });
writeFileSync('out/peek.png', canvas.toBuffer('image/png'));
