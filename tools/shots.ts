// node tools/shots.ts  -> out/fig/*.png|jpg : every picture used in the two books, drawn by the game's own code.
import { createCanvas, GlobalFonts, type Canvas } from '@napi-rs/canvas';
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { botInput } from '../src/core/bot.ts';
import { DT, SAATHI_ORDER, VIEW, WEAPONS, WEAPON_IDS } from '../src/core/data/arsenal.ts';
import { ENEMIES, ENEMY_KINDS } from '../src/core/data/enemies.ts';
import { MISSIONS, expectedLoadout, missionById } from '../src/core/data/missions.ts';
import { tr } from '../src/core/data/strings.ts';
import { spawn } from '../src/core/foes.ts';
import { STOP_R } from '../src/core/goals.ts';
import { applyChoice } from '../src/core/levelup.ts';
import { vision } from '../src/core/combat.ts';
import { STILL_KEYS, drawStill } from '../src/render/stills.ts';
import { ICON_IDS, drawIcon } from '../src/render/icons.ts';
import { createWorld, step } from '../src/core/sim.ts';
import type { MissionDef, ObstacleKind, PickupKind, WeaponId } from '../src/core/types.ts';
import { PAL, box, disc, drawEnemy, drawObstacle, drawPickup, drawSoldier, drawWorld, fxNew, fxStep, line, text, type Ctx } from '../src/render/draw.ts';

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
  const s = Math.min(1100 / chunk, 760 / (cols * m.size.w + (cols - 1) * 120));
  const cw = Math.round(m.size.w * s), ch = Math.round(chunk * s), gap = Math.round(120 * s);
  const cv = createCanvas(cols * cw + (cols - 1) * gap + 40, ch + 40);
  const c = ctxOf(cv);
  box(c, 0, 0, cv.width, cv.height, '#ffffff');
  for (let col = 0; col < cols; col++) {
    const y1 = m.size.h - col * chunk, y0 = y1 - chunk; // column 0 holds the bottom of the map (the start)
    c.save();
    c.translate(20 + col * (cw + gap), 20); c.beginPath(); c.rect(0, 0, cw, ch); c.clip();
    c.scale(s, s); c.translate(0, -y0);
    box(c, 0, 0, m.size.w, m.size.h, PAL.snow);
    for (let gy = 0; gy <= m.size.h; gy += 500) { line(c, 0, gy, m.size.w, gy, '#c9d4de', 2 / s); text(c, String(gy), 8 / s, gy + 12 / s, 13 / s, '#7b8a99'); }
    for (let gx = 500; gx < m.size.w; gx += 500) line(c, gx, 0, gx, m.size.h, '#c9d4de', 2 / s);
    const o = m.objective;
    if (o.kind === 'hold') { c.lineWidth = 5 / s; c.strokeStyle = PAL.green; c.strokeRect(o.zone.x, o.zone.y, o.zone.w, o.zone.h); }
    if (o.kind === 'deliver') o.stops.forEach((p, i) => { disc(c, p.x, p.y, STOP_R, 'rgba(39,174,96,0.18)', PAL.green, 4 / s); text(c, String(i + 1), p.x, p.y, 40, PAL.green, 'center', true); });
    if (o.kind === 'rescue') { disc(c, o.base.x, o.base.y, 50, 'rgba(39,174,96,0.2)', PAL.green, 4 / s); o.casualties.forEach((p, i) => { disc(c, p.x, p.y, STOP_R, 'rgba(214,48,49,0.15)', PAL.red, 4 / s); text(c, `C${i + 1}`, p.x, p.y, 36, PAL.red, 'center', true); }); }
    if (o.kind === 'climb') line(c, 0, o.summitY, m.size.w, o.summitY, PAL.green, 8 / s);
    for (const ob of m.obstacles) drawObstacle(c, ob.kind, ob.pos.x, ob.pos.y, ob.r);
    for (const b of m.boxes) drawPickup(c, b.kind, b.pos.x, b.pos.y, 0);
    for (const p of m.placed) {
      const a = ENEMIES[p.kind].attack;
      if (a.kind === 'mg') { c.beginPath(); c.moveTo(p.pos.x, p.pos.y); c.arc(p.pos.x, p.pos.y, a.range, p.facing - a.arc, p.facing + a.arc); c.closePath(); c.fillStyle = 'rgba(214,48,49,0.10)'; c.fill(); }
      drawEnemy(c, p.kind, p.pos.x, p.pos.y, p.facing, 1, false, false);
    }
    disc(c, m.start.x, m.start.y, 34, 'rgba(79,107,58,0.25)', PAL.olive, 4 / s);
    drawSoldier(c, m.start.x, m.start.y, -Math.PI / 2, null, false);
    c.restore();
    c.lineWidth = 2; c.strokeStyle = PAL.ink; c.strokeRect(20 + col * (cw + gap), 20, cw, ch);
  }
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

/** What one weapon looks like in use: the soldier in a ring of dummies, 2.5 s after the first shot. */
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
  const after = { aimed: 4, radial: 7, rail: 1, lob: 8, sky: 14, barrage: 24, orbit: 9 }[WEAPONS[id].pattern];
  let left = -1;
  for (let i = 0; i < 400 && left !== 0; i++) {
    step(w, { mx: 0, my: 0, pick: -1 });
    fxStep(fx, w.events);
    w.enemies.forEach((e, k) => { const h = home[k]; if (h) e.pos = { x: h.x, y: h.y }; e.touchCd = 9; }); // dummies stand still and never hit back
    if (left < 0 && (WEAPONS[id].pattern === 'orbit' || w.events.some((e) => e.type === 'fire' || e.type === 'rail'))) left = after;
    else if (left > 0) left--;
  }
  drawWorld(ctxOf(cv), w, fx, L);
  const crop = createCanvas(520, 520);
  crop.getContext('2d').drawImage(cv, 360 - 230, 704 - 230, 460, 460, 0, 0, 520, 520);
  saveJpg(crop, `wpn_${id}_${level}`);
}

if (only === 'all' || only === 'sprites') {
  sprite('fauji', (c) => drawSoldier(c, 0, 0, 0, null, false));
  sprite('fauji_carry', (c) => drawSoldier(c, 0, 0, 0, null, true));
  const bands = { rifle: '#ffffff', marksman: '#f1c40f', gunner: '#e67e22', medic: '#e74c3c' } as const;
  for (const k of SAATHI_ORDER) sprite(`saathi_${k}`, (c) => drawSoldier(c, 0, 0, 0, bands[k], false));
  for (const k of ENEMY_KINDS) sprite(`enemy_${k}`, (c) => drawEnemy(c, k, 0, 0, 0, 1, false, false), 200, k === 'bunker' || k === 'boss' ? 2 : 3);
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
