import { mkdirSync, writeFileSync } from 'node:fs';
import { createCanvas } from '@napi-rs/canvas';
import { drawSoldier, gearOf } from '../src/render/draw.ts';
import { drawCards } from '../src/app/card-face.ts';
import { describe } from '../src/app/cards.ts';
import { PASSIVE_IDS, VIEW } from '../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../src/core/data/missions.ts';
import { tr } from '../src/core/data/strings.ts';
import { applyChoice } from '../src/core/levelup.ts';
import { createWorld } from '../src/core/sim.ts';
import { box, type Ctx } from '../src/render/primitives.ts';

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
const lang = Number(process.argv[3] ?? 2);
if (process.argv[2] !== 'passive-cards' || (lang !== 0 && lang !== 1 && lang !== 2)) {
  throw new Error('Usage: node tools/peek.ts gear | passive-cards [0|1|2]');
}

const world = createWorld(missionById(1), 9, expectedLoadout(1));
for (const id of PASSIVE_IDS) applyChoice(world, { kind: 'passive', id, toLevel: 1 });
const views = PASSIVE_IDS.map(id => describe({ kind: 'passive', id, toLevel: 2 }, world));
const canvas = createCanvas(VIEW.w, VIEW.h);
const c = canvas.getContext('2d') as unknown as Ctx;
box(c, 0, 0, VIEW.w, VIEW.h, '#38505b');
drawCards(c, views, tr(lang));
mkdirSync('out', { recursive: true });
writeFileSync('out/peek.png', canvas.toBuffer('image/png'));
