// The 20 missions of Operation Tilak (all names fictional).
// Part 1 = Sher Choti: take the peak back (the owner's ten missions). Part 2 = Sarhad Paar: strike the camps.
// Maps are laid out once from a fixed seed, so every coordinate is stable data.
import { dist } from '../geom.ts';
import { rngNew, rndRange } from '../rng.ts';
import type {
  Box, Drop, EnemyKind, Loadout, MissionDef, Modifiers, Objective, Obstacle, ObstacleKind, PassiveId,
  Placed, Rect, Reward, SaathiKind, SpawnSide, Vec, Wave, WeaponId,
} from '../types.ts';

const S = Math.PI / 2; // facing south (down the screen, towards the soldier's start)
const NONE: Modifiers = { night: null, shelling: null, blizzard: null, rockfall: null, march: false };
const P = (x: number, y: number): Vec => ({ x, y });
const wv = (from: number, to: number, kind: EnemyKind, every: number, batch: number, where: SpawnSide = 'ring'): Wave =>
  ({ from, to, kind, every, batch, where });
const END = 9999;

type Spec = { n: number; kind: ObstacleKind; r: readonly [number, number]; area: Rect };
/** Place obstacles with a fixed seed. Nothing lands within 150 px of a keep-out point. */
function layout(seed: number, specs: readonly Spec[], keepOut: readonly Vec[]): Obstacle[] {
  const rng = rngNew(seed);
  const out: Obstacle[] = [];
  for (const s of specs) {
    let placed = 0;
    for (let guard = 0; placed < s.n && guard < s.n * 60; guard++) {
      const pos = P(Math.round(rndRange(rng, s.area.x, s.area.x + s.area.w)), Math.round(rndRange(rng, s.area.y, s.area.y + s.area.h)));
      const r = Math.round(rndRange(rng, s.r[0], s.r[1]));
      if (keepOut.some((k) => dist(k, pos) < 150)) continue;
      if (out.some((o) => dist(o.pos, pos) < o.r + r + 70)) continue;
      out.push({ kind: s.kind, pos, r });
      placed++;
    }
  }
  return out;
}
const all = (w: number, h: number): Rect => ({ x: 70, y: 70, w: w - 140, h: h - 140 });
const field = (w: number, h: number, rocks: number, bags: number, wire: number, ice: number, trucks: number): Spec[] => [
  { n: trucks, kind: 'truck', r: [40, 46], area: all(w, h) },
  { n: rocks, kind: 'rock', r: [26, 52], area: all(w, h) },
  { n: bags, kind: 'sandbag', r: [20, 24], area: all(w, h) },
  { n: wire, kind: 'wire', r: [36, 44], area: all(w, h) },
  { n: ice, kind: 'ice', r: [60, 95], area: all(w, h) },
];
const r2 = (x: number): number => Math.round(x * 100) / 100;
const scale = (id: number): { hp: number; dmg: number; growth: number } =>
  ({ hp: r2(1 + 0.03 * (id - 1)), dmg: r2(1 + 0.015 * (id - 1)), growth: r2(0.15 + 0.02 * (id - 1)) });
const radio = (id: number, mid: number) => [{ t: 1, key: `m${id}.start` }, { t: mid, key: `m${id}.mid` }];
const bunker = (x: number, y: number, facing = S, target = true): Placed => ({ kind: 'bunker', pos: P(x, y), facing, target });

type Draft = {
  id: number; key: string; name: string; size: { w: number; h: number }; start: Vec;
  objective: Objective; modifiers?: Partial<Modifiers>; waves: Wave[]; placed?: Placed[];
  specs: Spec[]; fixed?: Obstacle[]; boxes: Box[]; drops: Drop[]; maxAlive: number;
  par: { seconds: number; kills: number; hpLoss: number }; reward: Reward; mid: number;
  growth?: number;   // tuning only: replaces the growth the formula in scale() gives this mission
};
function mission(d: Draft): MissionDef {
  const placed = d.placed ?? [];
  const keep: Vec[] = [d.start, ...placed.map((p) => p.pos), ...d.boxes.map((b) => b.pos), ...(d.fixed ?? []).map((o) => o.pos)];
  const o = d.objective;
  if (o.kind === 'deliver') keep.push(...o.stops);
  if (o.kind === 'rescue') keep.push(o.base, ...o.casualties);
  return {
    id: d.id, key: d.key, name: d.name, part: d.id <= 10 ? 1 : 2, size: d.size, start: d.start,
    objective: d.objective, modifiers: { ...NONE, ...d.modifiers }, waves: d.waves, placed,
    obstacles: [...(d.fixed ?? []), ...layout(1999 * d.id, d.specs, keep)], boxes: d.boxes, drops: d.drops,
    radio: radio(d.id, d.mid), scale: { ...scale(d.id), ...(d.growth === undefined ? {} : { growth: d.growth }) }, maxAlive: d.maxAlive, par: d.par, reward: d.reward,
    coins: 100 + 20 * d.id,
  };
}

const ARENA = { w: 1500, h: 1800 };
const mid = (s: { w: number; h: number }): Vec => P(s.w / 2, s.h / 2);

export const MISSIONS: readonly MissionDef[] = [
  mission({
    id: 1, key: 'chowki', name: 'Chowki Bachao', size: { w: 1400, h: 1800 }, start: P(700, 940),
    objective: { kind: 'survive', seconds: 180 },
    waves: [wv(0, 60, 'sipahi', 1.0, 1), wv(60, 120, 'sipahi', 0.75, 2), wv(120, 180, 'sipahi', 0.55, 2)],
    specs: field(1400, 1800, 14, 6, 3, 0, 1), fixed: [{ kind: 'post', pos: P(700, 780), r: 46 }],
    boxes: [{ kind: 'dawai', pos: P(1000, 620) }, { kind: 'dawai', pos: P(380, 1420) }, { kind: 'goli', pos: P(1050, 1300) }],
    drops: [{ t: 110, kind: 'gussa' }], maxAlive: 120, par: { seconds: 180, kills: 280, hpLoss: 40 },
    reward: { kind: 'weapon', id: 'lmg' }, mid: 90,
  }),
  mission({
    id: 2, key: 'rasad', name: 'Rasad Pahuchao', size: { w: 1000, h: 6000 }, start: P(500, 5850),
    objective: { kind: 'deliver', stops: [P(500, 4300), P(380, 2600), P(540, 700)], holdSeconds: 8 },
    waves: [wv(0, END, 'sipahi', 0.9, 2), wv(30, END, 'tez', 2.5, 2), wv(20, END, 'sipahi', 7, 6, 'north')],
    specs: field(1000, 6000, 36, 12, 6, 3, 4),
    boxes: [{ kind: 'dawai', pos: P(700, 3600) }, { kind: 'goli', pos: P(300, 5000) }, { kind: 'dawai', pos: P(650, 1700) }],
    drops: [{ t: 90, kind: 'hawai' }], maxAlive: 140, par: { seconds: 300, kills: 650, hpLoss: 45 },
    reward: { kind: 'weapon', id: 'grenade' }, mid: 75,
  }),
  mission({
    id: 3, key: 'bunker', name: 'Bunker Todo', size: { w: 1500, h: 2300 }, start: P(750, 2150),
    objective: { kind: 'destroy' }, placed: [bunker(420, 1560), bunker(1080, 1020), bunker(750, 430)],
    waves: [wv(0, END, 'sipahi', 1.1, 2), wv(50, END, 'tez', 3, 2), wv(90, END, 'bhaari', 12, 1)],
    specs: field(1500, 2300, 24, 6, 4, 0, 2),
    boxes: [{ kind: 'dawai', pos: P(1200, 1700) }, { kind: 'goli', pos: P(300, 900) }, { kind: 'dawai', pos: P(1100, 500) }],
    drops: [{ t: 120, kind: 'gussa' }], maxAlive: 140, par: { seconds: 180, kills: 220, hpLoss: 50 },
    reward: { kind: 'weapon', id: 'mortar' }, mid: 100,
  }),
  mission({
    id: 4, key: 'saathi', name: 'Saathi Ko Bachao', size: { w: 1200, h: 4000 }, start: P(600, 3850),
    objective: { kind: 'rescue', casualties: [P(620, 420)], base: P(600, 3850), liftSeconds: 5 },
    waves: [wv(0, END, 'sipahi', 1.1, 2), wv(40, END, 'tez', 3.6, 2), wv(90, END, 'bhaari', 14, 1)],
    specs: field(1200, 4000, 28, 10, 5, 2, 3),
    boxes: [{ kind: 'dawai', pos: P(300, 2300) }, { kind: 'goli', pos: P(900, 3000) }, { kind: 'dawai', pos: P(880, 1100) }, { kind: 'dawai', pos: P(350, 3300) }],
    drops: [{ t: 60, kind: 'gussa' }, { t: 150, kind: 'tiranga' }], maxAlive: 150, par: { seconds: 300, kills: 420, hpLoss: 50 },
    reward: { kind: 'saathi', kinds: ['rifle'] }, mid: 120,
  }),
  mission({
    id: 5, key: 'raat', name: 'Raat Ka Hamla', size: ARENA, start: mid(ARENA),
    objective: { kind: 'survive', seconds: 240 }, modifiers: { night: { vision: 250, flareEvery: 32, flareFor: 6 } },
    waves: [wv(0, 240, 'sipahi', 0.9, 2), wv(40, 240, 'tez', 2.4, 3), wv(60, 240, 'sniper', 14, 1), wv(120, 240, 'bhaari', 12, 1)],
    specs: field(1500, 1800, 16, 8, 4, 0, 2),
    boxes: [{ kind: 'dawai', pos: P(400, 500) }, { kind: 'dawai', pos: P(1100, 1300) }, { kind: 'goli', pos: P(1150, 480) }],
    drops: [{ t: 70, kind: 'roshni' }, { t: 170, kind: 'roshni' }], maxAlive: 160, par: { seconds: 240, kills: 520, hpLoss: 50 },
    reward: { kind: 'saathi', kinds: ['marksman'] }, mid: 120,
  }),
  mission({
    id: 6, key: 'pul', name: 'Pul Par Kabza', size: { w: 460, h: 1700 }, start: P(230, 900),
    objective: { kind: 'hold', zone: { x: 40, y: 620, w: 380, h: 520 }, seconds: 210, maxLeaks: 12, graceSeconds: 4 },
    modifiers: { march: true },
    waves: [wv(0, 60, 'sipahi', 1.0, 1, 'north'), wv(60, 130, 'sipahi', 1.0, 2, 'north'), wv(130, 210, 'sipahi', 0.8, 2, 'north'), wv(50, 210, 'tez', 2.6, 2, 'north'), wv(90, 210, 'bhaari', 10, 1, 'north'), wv(110, 210, 'sniper', 18, 1, 'north')],
    specs: [{ n: 4, kind: 'sandbag', r: [20, 22], area: { x: 70, y: 660, w: 320, h: 420 } }, { n: 2, kind: 'wire', r: [40, 44], area: { x: 90, y: 260, w: 280, h: 200 } }, { n: 3, kind: 'rock', r: [26, 34], area: { x: 60, y: 1250, w: 340, h: 380 } }],
    boxes: [{ kind: 'dawai', pos: P(110, 1000) }, { kind: 'goli', pos: P(350, 760) }],
    drops: [{ t: 100, kind: 'gussa' }, { t: 170, kind: 'hawai' }], maxAlive: 150, par: { seconds: 210, kills: 350, hpLoss: 45 },
    reward: { kind: 'weapon', id: 'bayonet' }, mid: 105,
  }),
  mission({
    id: 7, key: 'top', name: 'Top Wala Morcha', size: ARENA, start: mid(ARENA),
    objective: { kind: 'survive', seconds: 240 }, modifiers: { shelling: { every: 3.5, count: 2, radius: 78, damage: 24, fuse: 1.5 } },
    waves: [wv(0, 240, 'sipahi', 0.9, 2), wv(30, 240, 'tez', 2.5, 2), wv(80, 240, 'bhaari', 11, 1), wv(100, 240, 'top', 18, 1)],
    specs: field(1500, 1800, 18, 8, 3, 0, 2),
    boxes: [{ kind: 'dawai', pos: P(380, 1350) }, { kind: 'dawai', pos: P(1120, 450) }, { kind: 'goli', pos: P(1100, 1380) }],
    drops: [{ t: 130, kind: 'tiranga' }], maxAlive: 160, par: { seconds: 240, kills: 470, hpLoss: 55 },
    reward: { kind: 'weapon', id: 'bofors' }, mid: 120,
  }),
  mission({
    id: 8, key: 'toofan', name: 'Barf Ka Toofan', size: ARENA, start: mid(ARENA),
    objective: { kind: 'survive', seconds: 300 }, modifiers: { blizzard: { playerSpeed: 0.75, enemySpeed: 0.7, vision: 300 } },
    waves: [wv(0, 300, 'sipahi', 0.7, 2), wv(30, 300, 'tez', 2.0, 3), wv(60, 300, 'bhaari', 8, 1), wv(120, 300, 'sniper', 16, 1)],
    specs: field(1500, 1800, 14, 6, 2, 7, 1),
    boxes: [{ kind: 'dawai', pos: P(420, 420) }, { kind: 'dawai', pos: P(1080, 1380) }, { kind: 'goli', pos: P(400, 1300) }],
    drops: [{ t: 120, kind: 'gussa' }, { t: 220, kind: 'tiranga' }], maxAlive: 180, par: { seconds: 300, kills: 850, hpLoss: 55 },
    reward: { kind: 'passive', id: 'jacket' }, mid: 150,
  }),
  mission({
    id: 9, key: 'chadhai', name: 'Aakhri Chadhai', size: { w: 900, h: 12000 }, start: P(450, 11850),
    objective: { kind: 'climb', summitY: 260, speed: 0.6 }, modifiers: { rockfall: { every: 2.0, damage: 22, speed: 200 } },
    placed: [bunker(300, 9800, S, false), bunker(620, 7600, S, false), bunker(320, 5400, S, false), bunker(560, 3200, S, false), bunker(400, 1200, S, false)],
    waves: [wv(0, END, 'sipahi', 1.4, 2), wv(40, END, 'sniper', 14, 1, 'north'), wv(70, END, 'bhaari', 12, 1, 'north')],
    specs: field(900, 12000, 70, 14, 8, 6, 3),
    boxes: [{ kind: 'dawai', pos: P(700, 10400) }, { kind: 'dawai', pos: P(200, 8400) }, { kind: 'goli', pos: P(700, 6400) }, { kind: 'dawai', pos: P(250, 4300) }, { kind: 'dawai', pos: P(650, 2200) }],
    drops: [{ t: 60, kind: 'hawai' }, { t: 150, kind: 'gussa' }], maxAlive: 150, par: { seconds: 360, kills: 300, hpLoss: 55 },
    reward: { kind: 'saathi', kinds: ['gunner', 'medic'] }, mid: 120,
  }),
  mission({
    id: 10, key: 'sherchoti', name: 'Sher Choti', size: { w: 1500, h: 2000 }, start: P(750, 1850),
    objective: { kind: 'boss' },
    placed: [{ kind: 'boss', pos: P(750, 360), facing: S, target: true }, bunker(430, 660, S, false), bunker(1070, 660, S, false)],
    waves: [wv(0, END, 'sipahi', 0.9, 2), wv(20, END, 'tez', 2.4, 2), wv(60, END, 'bhaari', 10, 1), wv(60, END, 'sniper', 18, 1), wv(120, END, 'top', 25, 1)],
    specs: field(1500, 2000, 22, 8, 3, 2, 2),
    boxes: [{ kind: 'dawai', pos: P(300, 1500) }, { kind: 'dawai', pos: P(1200, 1500) }, { kind: 'goli', pos: P(750, 1200) }, { kind: 'dawai', pos: P(750, 900) }],
    drops: [{ t: 60, kind: 'gussa' }, { t: 150, kind: 'hawai' }, { t: 240, kind: 'tiranga' }, { t: 300, kind: 'gussa' }],
    maxAlive: 180, par: { seconds: 360, kills: 700, hpLoss: 60 }, reward: { kind: 'mode', id: 'endless' }, mid: 200,
  }),
  // ---------------- Part 2: Sarhad Paar ----------------
  mission({
    id: 11, key: 'sarhadpaar', name: 'Sarhad Paar', size: ARENA, start: mid(ARENA),
    objective: { kind: 'survive', seconds: 240 },
    waves: [wv(0, 240, 'sipahi', 0.7, 2), wv(15, 240, 'tez', 2.0, 3), wv(40, 240, 'sniper', 12, 1), wv(60, 240, 'bhaari', 8, 1), wv(60, 240, 'drone', 5, 1), wv(150, 240, 'top', 20, 1)],
    specs: field(1500, 1800, 18, 8, 4, 2, 2),
    boxes: [{ kind: 'dawai', pos: P(400, 480) }, { kind: 'dawai', pos: P(1100, 1320) }, { kind: 'goli', pos: P(1120, 460) }],
    drops: [{ t: 100, kind: 'gussa' }, { t: 180, kind: 'hawai' }], maxAlive: 190, par: { seconds: 240, kills: 700, hpLoss: 55 },
    reward: { kind: 'coins', amount: 400 }, mid: 120,
  }),
  mission({
    id: 12, key: 'raatrasad', name: 'Raat Ki Rasad', size: { w: 1000, h: 6600 }, start: P(500, 6450),
    objective: { kind: 'deliver', stops: [P(420, 5000), P(600, 3500), P(380, 2000), P(520, 600)], holdSeconds: 8 },
    modifiers: { night: { vision: 260, flareEvery: 30, flareFor: 6 } },
    waves: [wv(0, END, 'sipahi', 0.8, 2), wv(20, END, 'tez', 2.2, 2), wv(40, END, 'sniper', 16, 1, 'north'), wv(60, END, 'bhaari', 11, 1)],
    specs: field(1000, 6600, 40, 13, 6, 3, 4),
    boxes: [{ kind: 'dawai', pos: P(720, 4300) }, { kind: 'goli', pos: P(280, 5600) }, { kind: 'dawai', pos: P(700, 2800) }, { kind: 'dawai', pos: P(300, 1300) }],
    drops: [{ t: 60, kind: 'roshni' }, { t: 150, kind: 'tiranga' }], maxAlive: 160, par: { seconds: 290, kills: 560, hpLoss: 55 },
    reward: { kind: 'coins', amount: 420 }, mid: 110,
  }),
  mission({
    id: 13, key: 'chaaradde', name: 'Chaar Adde', size: { w: 1600, h: 2400 }, start: P(800, 2250),
    objective: { kind: 'destroy' },
    placed: [bunker(380, 1700), bunker(1220, 1400), bunker(460, 900), bunker(1050, 420),
      { kind: 'top', pos: P(800, 1150), facing: S, target: false }, { kind: 'top', pos: P(1350, 700), facing: S, target: false }],
    waves: [wv(0, END, 'sipahi', 0.9, 2), wv(30, END, 'tez', 2.6, 2), wv(70, END, 'bhaari', 10, 1), wv(80, END, 'drone', 7, 1), wv(100, END, 'sniper', 18, 1)],
    specs: field(1600, 2400, 28, 8, 4, 2, 2),
    boxes: [{ kind: 'dawai', pos: P(1300, 1900) }, { kind: 'goli', pos: P(300, 1250) }, { kind: 'dawai', pos: P(800, 650) }, { kind: 'dawai', pos: P(300, 400) }],
    drops: [{ t: 90, kind: 'gussa' }, { t: 180, kind: 'hawai' }], maxAlive: 170, par: { seconds: 280, kills: 500, hpLoss: 55 },
    reward: { kind: 'coins', amount: 440 }, mid: 140,
  }),
  mission({
    id: 14, key: 'dosaathi', name: 'Do Saathi', size: { w: 1200, h: 3600 }, start: P(600, 3450),
    objective: { kind: 'rescue', casualties: [P(880, 1900), P(320, 480)], base: P(600, 3450), liftSeconds: 5 },
    modifiers: { blizzard: { playerSpeed: 0.92, enemySpeed: 0.75, vision: 360 } },
    waves: [wv(0, END, 'sipahi', 1.1, 2), wv(40, END, 'tez', 4.5, 2), wv(80, END, 'bhaari', 13, 1), wv(120, END, 'sniper', 22, 1)],
    specs: field(1200, 3600, 26, 9, 4, 6, 2),
    boxes: [{ kind: 'dawai', pos: P(300, 2600) }, { kind: 'goli', pos: P(900, 2900) }, { kind: 'dawai', pos: P(600, 1200) }, { kind: 'dawai', pos: P(900, 700) }],
    drops: [{ t: 70, kind: 'gussa' }, { t: 160, kind: 'tiranga' }, { t: 260, kind: 'hawai' }], maxAlive: 170, par: { seconds: 500, kills: 700, hpLoss: 60 },
    reward: { kind: 'coins', amount: 460 }, mid: 180,
  }),
  mission({
    id: 15, key: 'ghaati', name: 'Andheri Ghaati', size: ARENA, start: mid(ARENA),
    objective: { kind: 'survive', seconds: 270 },
    modifiers: { night: { vision: 260, flareEvery: 30, flareFor: 6 }, shelling: { every: 4.5, count: 2, radius: 76, damage: 24, fuse: 1.6 } },
    waves: [wv(0, 270, 'sipahi', 0.8, 2), wv(20, 270, 'tez', 2.2, 3), wv(50, 270, 'sniper', 13, 1), wv(80, 270, 'bhaari', 9, 1), wv(100, 270, 'drone', 6, 1)],
    specs: field(1500, 1800, 18, 8, 3, 0, 2),
    boxes: [{ kind: 'dawai', pos: P(380, 500) }, { kind: 'dawai', pos: P(1120, 1300) }, { kind: 'goli', pos: P(380, 1320) }, { kind: 'dawai', pos: P(1150, 460) }],
    drops: [{ t: 60, kind: 'roshni' }, { t: 140, kind: 'gussa' }, { t: 210, kind: 'tiranga' }], maxAlive: 180, par: { seconds: 270, kills: 700, hpLoss: 60 },
    reward: { kind: 'coins', amount: 480 }, mid: 135,
  }),
  mission({
    id: 16, key: 'aakhripul', name: 'Aakhri Pul', size: { w: 460, h: 1700 }, start: P(230, 900),
    objective: { kind: 'hold', zone: { x: 40, y: 620, w: 380, h: 520 }, seconds: 270, maxLeaks: 15, graceSeconds: 4 },
    modifiers: { march: true },
    waves: [wv(0, 60, 'sipahi', 0.85, 1, 'north'), wv(60, 130, 'sipahi', 1.25, 2, 'north'), wv(130, 270, 'sipahi', 1.0, 2, 'north'), wv(70, 270, 'tez', 4.5, 2, 'north'), wv(100, 270, 'bhaari', 10, 1, 'north'), wv(110, 270, 'sniper', 15, 1, 'north'), wv(150, 270, 'drone', 5, 1, 'north')],
    specs: [{ n: 4, kind: 'sandbag', r: [20, 22], area: { x: 70, y: 660, w: 320, h: 420 } }, { n: 3, kind: 'wire', r: [40, 44], area: { x: 90, y: 220, w: 280, h: 260 } }, { n: 3, kind: 'rock', r: [26, 34], area: { x: 60, y: 1250, w: 340, h: 380 } }],
    boxes: [{ kind: 'dawai', pos: P(110, 1000) }, { kind: 'goli', pos: P(350, 760) }, { kind: 'dawai', pos: P(350, 1060) }],
    drops: [{ t: 80, kind: 'gussa' }, { t: 160, kind: 'hawai' }, { t: 230, kind: 'tiranga' }], maxAlive: 170, par: { seconds: 270, kills: 390, hpLoss: 55 },
    reward: { kind: 'coins', amount: 500 }, mid: 135,
  }),
  mission({
    id: 17, key: 'topjawab', name: 'Top Ka Jawab', size: { w: 1600, h: 2400 }, start: P(800, 2250),
    objective: { kind: 'destroy' }, modifiers: { shelling: { every: 4, count: 2, radius: 76, damage: 24, fuse: 1.6 } },
    placed: [{ kind: 'top', pos: P(340, 1350), facing: S, target: true }, { kind: 'top', pos: P(1260, 950), facing: S, target: true }, { kind: 'top', pos: P(800, 380), facing: S, target: true },
      bunker(640, 1500, S, false), bunker(1000, 700, S, false)],
    waves: [wv(0, END, 'sipahi', 0.9, 2), wv(25, END, 'tez', 2.4, 2), wv(60, END, 'bhaari', 9, 1), wv(60, END, 'drone', 8, 1), wv(90, END, 'sniper', 17, 1)],
    specs: field(1600, 2400, 28, 8, 4, 2, 2),
    boxes: [{ kind: 'dawai', pos: P(1300, 1900) }, { kind: 'goli', pos: P(300, 1900) }, { kind: 'dawai', pos: P(700, 1050) }, { kind: 'dawai', pos: P(1300, 400) }],
    drops: [{ t: 80, kind: 'gussa' }, { t: 170, kind: 'tiranga' }], maxAlive: 170, par: { seconds: 240, kills: 300, hpLoss: 60 },
    reward: { kind: 'coins', amount: 520 }, mid: 130,
  }),
  mission({
    id: 18, key: 'safed', name: 'Safed Andhera', size: ARENA, start: mid(ARENA),
    objective: { kind: 'survive', seconds: 300 },
    modifiers: { blizzard: { playerSpeed: 0.78, enemySpeed: 0.72, vision: 280 }, night: { vision: 280, flareEvery: 28, flareFor: 7 } },
    waves: [wv(0, 300, 'sipahi', 0.65, 2), wv(20, 300, 'tez', 1.9, 3), wv(45, 300, 'bhaari', 7, 1), wv(90, 300, 'sniper', 14, 1), wv(120, 300, 'drone', 6, 1), wv(180, 300, 'top', 22, 1)],
    specs: field(1500, 1800, 16, 6, 2, 8, 1),
    boxes: [{ kind: 'dawai', pos: P(420, 420) }, { kind: 'dawai', pos: P(1080, 1380) }, { kind: 'goli', pos: P(400, 1300) }, { kind: 'dawai', pos: P(1100, 440) }],
    drops: [{ t: 80, kind: 'roshni' }, { t: 150, kind: 'gussa' }, { t: 230, kind: 'tiranga' }], maxAlive: 200, par: { seconds: 300, kills: 950, hpLoss: 60 },
    reward: { kind: 'coins', amount: 540 }, mid: 150,
  }),
  mission({
    id: 19, key: 'kathin', name: 'Kathin Chadhai', size: { w: 900, h: 14000 }, start: P(450, 13850),
    objective: { kind: 'climb', summitY: 260, speed: 0.6 },
    modifiers: { rockfall: { every: 1.9, damage: 20, speed: 215 }, shelling: { every: 8, count: 1, radius: 74, damage: 20, fuse: 1.6 } },
    placed: [bunker(300, 11900, S, false), bunker(620, 9900, S, false), bunker(300, 7900, S, false), bunker(600, 5900, S, false), bunker(380, 3900, S, false), bunker(540, 1900, S, false)],
    waves: [wv(0, END, 'sipahi', 1.2, 2), wv(30, END, 'sniper', 12, 1, 'north'), wv(60, END, 'bhaari', 10, 1, 'north')],
    specs: field(900, 14000, 82, 16, 9, 7, 3),
    boxes: [{ kind: 'dawai', pos: P(700, 12600) }, { kind: 'dawai', pos: P(200, 10800) }, { kind: 'goli', pos: P(700, 8800) }, { kind: 'dawai', pos: P(200, 6800) }, { kind: 'dawai', pos: P(700, 4800) }, { kind: 'dawai', pos: P(250, 2800) }],
    drops: [{ t: 50, kind: 'hawai' }, { t: 130, kind: 'gussa' }, { t: 210, kind: 'tiranga' }], maxAlive: 160, par: { seconds: 480, kills: 400, hpLoss: 60 },
    reward: { kind: 'coins', amount: 560 }, mid: 150,
  }),
  mission({
    id: 20, key: 'sargana', name: 'Sargana Ka Adda', size: { w: 1500, h: 2500 }, start: P(750, 2350),
    objective: { kind: 'boss' },
    placed: [{ kind: 'boss', pos: P(750, 340), facing: S, target: true }, bunker(400, 760, S, false), bunker(1100, 760, S, false), bunker(750, 1150, S, false),
      { kind: 'top', pos: P(250, 380), facing: S, target: false }, { kind: 'top', pos: P(1250, 380), facing: S, target: false }],
    waves: [wv(0, END, 'sipahi', 0.8, 2), wv(15, END, 'tez', 2.1, 3), wv(45, END, 'bhaari', 8, 1), wv(50, END, 'sniper', 15, 1), wv(100, END, 'drone', 7, 1), wv(140, END, 'top', 24, 1)],
    specs: field(1500, 2500, 28, 9, 4, 2, 2),
    boxes: [{ kind: 'dawai', pos: P(300, 1900) }, { kind: 'dawai', pos: P(1200, 1900) }, { kind: 'goli', pos: P(750, 1600) }, { kind: 'dawai', pos: P(250, 1150) }, { kind: 'dawai', pos: P(1250, 1150) }],
    drops: [{ t: 50, kind: 'gussa' }, { t: 130, kind: 'hawai' }, { t: 210, kind: 'tiranga' }, { t: 290, kind: 'gussa' }, { t: 370, kind: 'hawai' }],
    maxAlive: 200, par: { seconds: 420, kills: 750, hpLoss: 65 }, reward: { kind: 'coins', amount: 1000 }, mid: 240,
  }),
];

/** Endless Mode: one more mission record with a generated wave list. A tier is 30 seconds. */
function endlessWaves(): Wave[] {
  const ws: Wave[] = [];
  for (let tier = 0; tier <= 40; tier++) ws.push(wv(tier * 30, tier === 40 ? END : tier * 30 + 30, 'sipahi', Math.max(0.25, r2(1 - 0.03 * tier)), tier < 12 ? 2 : 3));
  ws.push(wv(60, END, 'tez', 2.5, 2), wv(120, END, 'bhaari', 9, 1), wv(180, END, 'sniper', 14, 1), wv(240, END, 'top', 20, 1), wv(300, END, 'drone', 6, 1), wv(0, END, 'boss', 300, 1));
  return ws;
}
const CRATES = ['gussa', 'hawai', 'tiranga', 'roshni'] as const;
export const ENDLESS: MissionDef = {
  ...mission({
    id: 21, key: 'endless', name: 'Endless Mode', size: ARENA, start: mid(ARENA), objective: { kind: 'survive', seconds: 360000 },
    waves: endlessWaves(), specs: field(1500, 1800, 16, 8, 4, 2, 2),
    boxes: [{ kind: 'dawai', pos: P(400, 480) }, { kind: 'dawai', pos: P(1100, 1320) }, { kind: 'goli', pos: P(1120, 460) }, { kind: 'dawai', pos: P(380, 1340) }],
    drops: Array.from({ length: 60 }, (_, i) => ({ t: 60 * (i + 1), kind: CRATES[i % 4] ?? 'gussa' })),
    maxAlive: 220, par: { seconds: 0, kills: 0, hpLoss: 0 }, reward: { kind: 'coins', amount: 0 }, mid: 300,
  }),
  scale: { hp: 1, dmg: 1.1, growth: 0.3 }, coins: 0,
};

export function missionById(id: number): MissionDef {
  if (id === ENDLESS.id) return ENDLESS;
  const m = MISSIONS.find((x) => x.id === id);
  if (!m) throw new Error(`no mission ${id}`);
  return m;
}

/** Items that open on total stars instead of on a mission win. */
export const STAR_UNLOCKS: readonly { stars: number; reward: Reward }[] = [
  { stars: 6, reward: { kind: 'weapon', id: 'sniper' } },
  { stars: 10, reward: { kind: 'passive', id: 'helmet' } },
  { stars: 14, reward: { kind: 'passive', id: 'dawai' } },
];

/** What the level-up cards may offer, given the missions already won and the stars held. */
export function loadoutFor(wonIds: readonly number[], stars: number): Loadout {
  const weapons: WeaponId[] = ['insas'];
  const passives: PassiveId[] = [];
  const saathi: SaathiKind[] = [];
  const rewards = [...MISSIONS.filter((m) => wonIds.includes(m.id)).map((m) => m.reward), ...STAR_UNLOCKS.filter((u) => stars >= u.stars).map((u) => u.reward)];
  for (const r of rewards) {
    if (r.kind === 'weapon') weapons.push(r.id);
    else if (r.kind === 'passive') passives.push(r.id);
    else if (r.kind === 'saathi') saathi.push(...r.kinds);
  }
  return { weapons, passives, saathi };
}

/** The loadout a player normally has on first reaching mission `id` (two stars per earlier mission). */
export function expectedLoadout(id: number): Loadout {
  const won = MISSIONS.filter((m) => m.id < id).map((m) => m.id);
  return loadoutFor(won, Math.min(60, 2 * won.length));
}
