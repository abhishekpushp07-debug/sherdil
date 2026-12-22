// node tools/shots.ts  -> out/fig/*.png|jpg : every picture used in the two books, drawn by the game's own code.
import { createCanvas, GlobalFonts, type Canvas } from '@napi-rs/canvas';
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import shop from '../design/shop.json' with { type: 'json' };
import { botInput } from '../src/core/bot.ts';
import { DT, SAATHI_ORDER, VIEW, WEAPONS, WEAPON_IDS } from '../src/core/data/arsenal.ts';
import { ENEMY_KINDS } from '../src/core/data/enemies.ts';
import { MISSIONS, expectedLoadout, missionById } from '../src/core/data/missions.ts';
import { tr } from '../src/core/data/strings.ts';
import { spawn } from '../src/core/foes.ts';
import { applyChoice } from '../src/core/levelup.ts';
import { vision } from '../src/core/combat.ts';
import { STILL_KEYS, drawStill } from '../src/render/stills.ts';
import { ICON_IDS, drawIcon } from '../src/render/icons.ts';
import { createWorld, step } from '../src/core/sim.ts';
import type { MissionDef, ObstacleKind, PickupKind, WeaponId } from '../src/core/types.ts';
import { PAL, box, drawEnemy, drawObstacle, drawPickup, drawPreview, drawSoldier, drawWorld, fxNew, fxStep, text, type Ctx } from '../src/render/draw.ts';
import { lookFor } from '../src/render/look.ts';
import { camera } from '../src/render/navigation.ts';
import { drawPlan } from '../src/render/plan.ts';

const OUT = 'out/fig';
mkdirSync(OUT, { recursive: true });
for (const f of ['/usr/share/fonts/opentype/inter/Inter-Medium.otf', '/usr/share/fonts/opentype/inter/Inter-Bold.otf']) GlobalFonts.registerFromPath(f, 'system-ui');
const L = tr(2);
const ctxOf = (cv: Canvas): Ctx => cv.getContext('2d') as unknown as Ctx;
const savePng = (cv: Canvas, name: string): void => writeFileSync(`${OUT}/${name}.png`, cv.toBuffer('image/png'));
const saveJpg = (cv: Canvas, name: string): void => writeFileSync(`${OUT}/${name}.jpg`, cv.toBuffer('image/jpeg', 82));
const only = process.argv[2] ?? 'all';
const frameInfo: Record<string, unknown[]> = {};

/** Game frames: the bot plays, and we photograph the screen at chosen moments. */
function frames(id: number, seed: number, fractions: readonly number[], tag = ''): void {
  const dry = createWorld(missionById(id), seed, expectedLoadout(id));
  while (dry.status === 'playing' || dry.status === 'choosing') step(dry, botInput(dry));
  const total = dry.tick;
  const at = fractions.map((f) => Math.max(30, Math.round(total * f)));
  const w = createWorld(missionById(id), seed, expectedLoadout(id));
  const fx = fxNew(true);
  const cv = createCanvas(VIEW.w, VIEW.h);
  const small = createCanvas(450, 800);
  let k = 0;
  while ((w.status === 'playing' || w.status === 'choosing') && k < at.length) {
    step(w, botInput(w));
    if (w.status === 'choosing') continue;
    fxStep(fx, w.events);
    if (w.tick === at[k]) {
      drawWorld(ctxOf(cv), w, fx, L);
      small.getContext('2d').drawImage(cv, 0, 0, 450, 800);
      saveJpg(small, `frame_m${id}_${tag}${k + 1}`);
      const near = (r: number): number => w.enemies.filter((e) => (e.pos.x - w.p.pos.x) ** 2 + (e.pos.y - w.p.pos.y) ** 2 < r * r).length;
      (frameInfo[`${id}${tag}`] ??= []).push({
        seed, hurtBy: { ...w.stats.hurtBy },
        t: Math.round(w.tick * DT), hp: Math.round(w.p.hp), maxHp: w.p.maxHp, level: w.p.level, kills: w.stats.kills, alive: w.enemies.length, near: near(300),
        weapons: Object.entries(w.p.weapons).filter(([, v]) => v > 0).map(([n, v]) => `${n} ${v}`), saathi: w.saathi.length, step: w.goal.step, leaks: w.goal.leaks,
        tick: w.tick, inView: Object.fromEntries(ENEMY_KINDS.map((kd) => [kd, w.enemies.filter((e) => e.kind === kd && Math.abs(e.pos.x - w.p.pos.x) < 380 && Math.abs(e.pos.y - w.p.pos.y) < 700).length]).filter(([, n]) => (n as number) > 0)),
        targets: w.enemies.filter((e) => e.target).length, bunkers: w.enemies.filter((e) => e.kind === 'bunker').length, aiming: w.enemies.filter((e) => e.aimAt).length,
        rocks: w.shots.filter((x) => x.side === 'rock').length, bullets: w.shots.filter((x) => x.side === 'them').length, dark: vision(w) < 9000, gussa: Math.ceil(w.p.gussa), tiranga: Math.ceil(w.p.tiranga), outside: w.goal.outside > 0,
        passives: Object.entries(w.p.passives).filter(([, v]) => v > 0).map(([n, v]) => `${n} ${v}`), saathiLevel: w.saathiLevel, josh: w.pickups.filter((x) => x.kind === 'josh').length,
        warnings: w.blasts.filter((x) => x.side === 'them').length, crates: w.pickups.filter((x) => x.kind !== 'josh').length, x: Math.round(w.p.pos.x), y: Math.round(w.p.pos.y), carrying: w.p.carrying,
      });
      k++;
    }
  }
  console.log(`frames m${id}: ${k} shots, run ${Math.round(total * DT)} s`);
}

/** A plan of the whole map. Tall maps are cut into columns that read bottom-left to top-right. */
function mapPlan(m: MissionDef): void {
  const chunk = Math.min(m.size.h, 3200);
  const cols = Math.ceil(m.size.h / chunk);
  const w = 760, h = 1100;
  const s = Math.min(h / chunk, w / (cols * m.size.w + (cols - 1) * 120));
  const cw = Math.round(m.size.w * s), ch = Math.round(chunk * s), gap = Math.round(120 * s);
  const cv = createCanvas(cols * cw + (cols - 1) * gap + 40, ch + 40);
  const c = ctxOf(cv);
  box(c, 0, 0, cv.width, cv.height, '#ffffff');
  // Centre the full design area on the cropped canvas to keep its 20 px margins.
  drawPlan(c, m, { x: (cv.width - w) / 2, y: (cv.height - h) / 2, w, h }, true);
  savePng(cv, `map_m${m.id}`);
}

/** One sprite, three times life size, on plain snow. */
function sprite(name: string, drawIt: (c: Ctx) => void, size = 200, k = 3): void {
  const cv = createCanvas(size, size);
  const c = ctxOf(cv);
  box(c, 0, 0, size, size, PAL.snow);
  c.translate(size / 2, size / 2); c.scale(k, k);
  drawIt(c);
  savePng(cv, `spr_${name}`);
}

const lookSize = 200;
const defaultWearing = { uniform: 'jungle', gun: 'steel', helmet: 'standard' };
const lookGroups = [
  { category: 'uniforms', label: 'Uniforms', slot: 'uniform', items: shop.uniforms },
  { category: 'guns', label: 'Rifle finishes', slot: 'gun', items: shop.guns },
  { category: 'helmets', label: 'Helmets', slot: 'helmet', items: shop.helmets },
] as const;

function lookShot(name: string, wearing: Parameters<typeof lookFor>[0]): Canvas {
  const cv = createCanvas(lookSize, lookSize);
  const c = ctxOf(cv);
  box(c, 0, 0, lookSize, lookSize, PAL.snow);
  c.translate(lookSize / 2, 118);
  // The six-times sprite is taller than the tile with its rifle upright.
  c.scale(0.67, 0.67);
  drawPreview(c, 0, 0, lookFor(wearing));
  savePng(cv, name);
  return cv;
}

type LookSheetRow = Readonly<{ label: string; tiles: readonly { id: string; image: Canvas }[] }>;

function lookSheet(rows: readonly LookSheetRow[]): void {
  const margin = 38, gap = 16, labelHeight = 36, rowHeight = 294, headerHeight = 100;
  const rowWidth = (count: number) => count * (lookSize + gap) - gap;
  const width = 2 * margin + Math.max(...rows.map(row => rowWidth(row.tiles.length)));
  const height = headerHeight + rows.length * rowHeight + 12;
  const cv = createCanvas(width, height);
  const c = ctxOf(cv), native = cv.getContext('2d');
  box(c, 0, 0, width, height, '#0f202d');
  text(c, 'Tactical looks', margin, 52, 46, '#f5e2ba', 'left', true);
  for (const [index, row] of rows.entries()) {
    const y = headerHeight + index * rowHeight;
    box(c, margin, y, width - 2 * margin, 1, '#395368');
    text(c, row.label, margin, y + 22, 25, '#f5e2ba', 'left', true);
    text(c, String(row.tiles.length), width - margin, y + 22, 22, '#b8c9d3', 'right');
    const startX = Math.floor((width - rowWidth(row.tiles.length)) / 2);
    for (const [tileIndex, tile] of row.tiles.entries()) {
      const x = startX + tileIndex * (lookSize + gap);
      native.drawImage(tile.image, x, y + 46);
      box(c, x, y + 46 + lookSize, lookSize, labelHeight, '#182e3e');
      text(c, tile.id, x + lookSize / 2, y + 46 + lookSize + labelHeight / 2, 21, '#eff4f6', 'center', true);
    }
  }
  savePng(cv, 'look_sheet');
}

/** What one weapon looks like in use: the soldier in a ring of dummies, sampled during its first action. */
function weaponShot(id: WeaponId, level: number): void {
  const range: MissionDef = { ...missionById(1), waves: [], obstacles: [], boxes: [], drops: [], radio: [] }; // an empty firing range
  const w = createWorld(range, 5, { weapons: [id, 'insas'], passives: [], saathi: [] });
  w.p.weapons.insas = id === 'insas' ? level : 0;
  if (id !== 'insas') w.p.weapons[id] = level;
  w.tick = 1;
  for (let i = 0; i < 26; i++) { const a = (i / 26) * Math.PI * 2, r = 110 + (i % 3) * 70; const e = spawn(w, i % 7 === 0 ? 'bhaari' : 'sipahi', { x: w.p.pos.x + Math.cos(a) * r, y: w.p.pos.y + Math.sin(a) * r }, a + Math.PI, false); e.hp = e.maxHp = 9999; }
  const home = w.enemies.map((e) => ({ x: e.pos.x, y: e.pos.y }));
  const fx = fxNew(false);
  const cv = createCanvas(VIEW.w, VIEW.h);
  const after = { aimed: 3, radial: 4, rail: 1, lob: 8, sky: 14, barrage: 24, orbit: 9 }[WEAPONS[id].pattern];
  let left = -1;
  for (let i = 0; i < 400 && left !== 0; i++) {
    step(w, { mx: 0, my: 0, pick: -1 });
    fxStep(fx, w.events);
    w.enemies.forEach((e, k) => { const h = home[k]; if (h) e.pos = { x: h.x, y: h.y }; e.touchCd = 9; }); // dummies stand still and never hit back
    if (left < 0 && (WEAPONS[id].pattern === 'orbit' || w.events.some((e) => e.type === 'fire' || e.type === 'rail'))) left = after;
    else if (left > 0) left--;
  }
  if (id === 'bofors') {
    // The barrage can scatter outside the phone. Frame all the actual marks and
    // outline the live viewport, without moving a dummy or changing the seed.
    const cam = camera(w);
    const pad = 220; // 160 px maximum radius + 50 px scatter + a small margin
    const width = VIEW.w + pad * 2, height = VIEW.h + 2 * (pad + 64);
    const full = createCanvas(width, height);
    const c = ctxOf(full);
    c.fillStyle = PAL.snowDeep;
    c.fillRect(0, 0, width, height);
    c.translate(pad, pad + 64);
    drawWorld(c, w, fx, L, null, false);
    c.strokeStyle = PAL.voidBlue;
    c.lineWidth = 3;
    c.strokeRect(0, 0, VIEW.w, VIEW.h);
    const spec = WEAPONS.bofors.levels[level - 1]!;
    if (w.blasts.length !== spec.count) throw new Error('Incomplete barrage');
    for (const b of w.blasts) {
      const x = b.pos.x - cam.x + pad, y = b.pos.y - cam.y + pad + 64;
      if (b.r !== spec.area || Math.min(x, width - x, y, height - y) < b.r)
        throw new Error('Bofors warning cropped or wrong radius');
    }
    const crop = createCanvas(520, Math.round(520 * height / width));
    crop.getContext('2d').drawImage(full, 0, 0, 520, crop.height);
    saveJpg(crop, `wpn_${id}_${level}`);
    return;
  }
  drawWorld(ctxOf(cv), w, fx, L);
  const crop = createCanvas(520, 520);
  const half = id === 'grenade' || id === 'mortar' ? VIEW.w / 2 : 230;
  crop.getContext('2d').drawImage(cv, VIEW.w / 2 - half, 704 - half, 2 * half, 2 * half, 0, 0, 520, 520);
  saveJpg(crop, `wpn_${id}_${level}`);
}

if (only === 'all' || only === 'sprites') {
  sprite('fauji', (c) => drawSoldier(c, 0, 0, 0, null, false));
  sprite('fauji_carry', (c) => drawSoldier(c, 0, 0, 0, null, true));
  const bands = { rifle: '#ffffff', marksman: '#f1c40f', gunner: '#e67e22', medic: '#e74c3c' } as const;
  for (const k of SAATHI_ORDER) sprite(`saathi_${k}`, (c) => drawSoldier(c, 0, 0, 0, bands[k], false));
  for (const k of ENEMY_KINDS) sprite(`enemy_${k}`, (c) => drawEnemy(c, k, 0, 0, 0, 1, false, false), 200, k === 'bunker' ? 1.75 : k === 'boss' ? 2 : 3);
  for (const k of ['rock', 'sandbag', 'post', 'truck', 'wire', 'ice'] as ObstacleKind[]) sprite(`obj_${k}`, (c) => drawObstacle(c, k, 0, 0, k === 'sandbag' ? 22 : 40), 200, k === 'sandbag' ? 3 : 2);
  for (const k of ['josh', 'dawai', 'goli', 'hawai', 'roshni', 'gussa', 'tiranga'] as PickupKind[]) sprite(`pick_${k}`, (c) => drawPickup(c, k, 0, 0, 0), 200, 4);
  console.log('sprites done');
}
if (only === 'all' || only === 'weapons') { for (const id of WEAPON_IDS) for (let lv = 1; lv <= 8; lv++) weaponShot(id, lv); console.log('weapon shots done'); }
if (only === 'all' || only === 'maps') { for (const m of MISSIONS) mapPlan(m); console.log('maps done'); }
if (only === 'all' || only === 'frames') {
  const N = Number(process.argv[3] ?? 28); // 28 pictures per mission, as printed in the Game Bible
  const spread = (n: number): number[] => Array.from({ length: n }, (_, i) => 0.03 + (0.95 * i) / (n - 1));
  const one = Number(process.argv[4] ?? 0);   // node tools/shots.ts frames 28 7  -> only mission 7 (a few seconds instead of minutes)
  for (const m of MISSIONS) if (one === 0 || one === m.id) frames(m.id, 1999, spread(N));
  if (one === 0 || one === 21) frames(21, 1999, spread(24));
  // The last moments of one lost run, for every mission the bot ever lost.
  const data = JSON.parse(readFileSync('design/data.json', 'utf8')) as { runs: Record<string, { results: { seed: number; won: boolean }[] }> };
  for (const m of MISSIONS) { if (one !== 0 && one !== m.id) continue; const lost = data.runs[String(m.id)]?.results.find((r) => !r.won); if (lost) frames(m.id, lost.seed, [0.84, 0.9, 0.94, 0.97, 0.985, 0.998], 'L'); }
  // One mission only: keep what is already recorded for the others.
  const old = one !== 0 && existsSync(`${OUT}/frames.json`) ? (JSON.parse(readFileSync(`${OUT}/frames.json`, 'utf8')) as Record<string, unknown[]>) : {};
  writeFileSync(`${OUT}/frames.json`, JSON.stringify({ ...old, ...frameInfo }));
}
if (only === 'all' || only === 'stills') {
  for (const key of STILL_KEYS) { const cv = createCanvas(640, 520); drawStill(ctxOf(cv), key); writeFileSync(`${OUT}/still_${key.replace(/\./g, '_')}.jpg`, cv.toBuffer('image/jpeg', 88)); }
  console.log('stills done');
}
// One sheet with every icon at card size (96) and at HUD size (40).
if (only === 'all' || only === 'icons') {
  const cv = createCanvas(ICON_IDS.length * 110 + 10, 170);
  const c = ctxOf(cv);
  box(c, 0, 0, cv.width, cv.height, '#ffffff');
  ICON_IDS.forEach((id, i) => { drawIcon(c, id, 10 + i * 110, 10, 96); drawIcon(c, id, 38 + i * 110, 120, 40); });
  savePng(cv, 'icons');
  console.log('icons done');
}
if (only === 'looks') {
  const total = lookGroups.reduce((count, { items }) => count + items.length, 0);
  if (total !== 26 || lookGroups.some(({ items }) => new Set(items.map(({ id }) => id)).size !== items.length)) {
    throw new Error('Expected 26 distinct shop pictures across the three categories');
  }
  const rows = lookGroups.map(({ category, label, slot, items }) => ({
    label,
    tiles: items.map(({ id }) => ({ id, image: lookShot(`look_${category}_${id}`, { ...defaultWearing, [slot]: id }) })),
  }));
  lookSheet(rows);
  console.log(`${total} look pictures written`);
  console.log('out/fig/look_sheet.png');
}
// A tall "poster" frame for the covers: mission 10, late in the fight.
if (only === 'all' || only === 'cover') {
  const w = createWorld(missionById(10), 1999, expectedLoadout(10));
  const fx = fxNew(true);
  for (let i = 0; i < 235 / DT && (w.status === 'playing' || w.status === 'choosing'); i++) { step(w, botInput(w)); if (w.status !== 'choosing') fxStep(fx, w.events); }
  for (const c of w.choices) { applyChoice(w, c); break; }
  const cv = createCanvas(VIEW.w, VIEW.h);
  drawWorld(ctxOf(cv), w, fx, L);
  saveJpg(cv, 'cover');
}
