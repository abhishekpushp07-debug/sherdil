// Draw the world and its effects in logical canvas coordinates.
import { BLADE_R, DT, PLAYER, POWERS, VIEW, WEAPONS } from '../core/data/arsenal.ts';
import { ENEMIES, SOLID } from '../core/data/enemies.ts';
import { bossShielded } from '../core/foes.ts';
import { STOP_R } from '../core/goals.ts';
import { vision } from '../core/combat.ts';
import type { Blast, EnemyKind, GameEvent, ObstacleKind, PickupKind, Saathi, SaathiKind, Vec, World } from '../core/types.ts';
import { camera, radioTopFor } from './navigation.ts';
import { drawPickupIcon } from './pickup-icon.ts';
import { drawHud } from './hud.ts';
import { crateBob, planePos, PLANE_OUTLINE, PLANE_SECONDS, tintAlpha } from './hudmath.ts';
export { drawHud as hud } from './hud.ts';
import { arrowList, summitClearance } from './hud-edge.ts';
import { drawHudArrow } from './field-cue.ts';
import { drawStick, type Stick } from './field-stick.ts';
import { darkness, isHidden, streak, warnFill } from './weather.ts';
import { box, disc, hash, line, PAL, text, type Ctx } from './primitives.ts';

export { box, disc, hash, line, PAL, text, type Ctx } from './primitives.ts';
export type { Stick } from './field-stick.ts';
export { camera, radioTopFor } from './navigation.ts';

function turned(c: Ctx, x: number, y: number, a: number, f: () => void): void {
  c.save(); c.translate(x, y); c.rotate(a); f(); c.restore();
}

// ---- sprites (all drawn facing +x, then rotated) ----
export type SoldierLook = { readonly body: string; readonly dark: string };

export function gearOf(player: Pick<World['p'], 'passives'>) {
  return { jacket: player.passives.jacket > 0, helmet: player.passives.helmet > 0 };
}

export function drawSoldier(
  c: Ctx, x: number, y: number, face: number, band: string | null, carrying: boolean, look?: SoldierLook,
  gear?: ReturnType<typeof gearOf>,
): void {
  const body = look?.body ?? PAL.olive;
  const dark = look?.dark ?? PAL.oliveDark;
  disc(c, x + 2, y + 4, PLAYER.r, 'rgba(0,0,0,0.18)');
  turned(c, x, y, face, () => {
    box(c, -13, -7, 8, 14, dark, undefined, 2);      // pack
    line(c, 4, 6, 24, 6, PAL.gun, 4);                // rifle
    disc(c, 0, 0, PLAYER.r, body, dark);            // body
    if (gear?.jacket) {
      box(c, -11, -9, 16, 18, PAL.ink, undefined, 3);
      box(c, -10, -8, 14, 16, dark, undefined, 2);
      for (const y of [-5, 0, 5]) line(c, -9, y, -5, y, PAL.bagDark, 1.4);
    }
    if (gear?.helmet) {
      disc(c, 3, 0, 10, dark, PAL.ink, 1.6);
      disc(c, 3.5, 0, 8.4, body);
      c.beginPath();
      c.arc(3.5, 0, 6.8, -1.25, -0.12);
      c.strokeStyle = PAL.bag;
      c.lineWidth = 1.8;
      c.stroke();
    } else {
      disc(c, 3, 0, 8.5, dark);
      disc(c, 5, 0, 3, body);
    }
    if (band) disc(c, -5, -9, 4.5, band, PAL.ink, 1.4);
  });
  if (carrying) { disc(c, x - 10, y - 12, 9, PAL.olive, PAL.oliveDark); box(c, x - 14, y - 15, 8, 3, PAL.white); box(c, x - 11.5, y - 17.5, 3, 8, PAL.red); }
}
// The simulation indexes the formation by join order. Sort a copy for painting.
export function squadOrder(squad: readonly Saathi[]): Saathi[] {
  return [...squad].sort((a, b) => a.pos.y - b.pos.y);
}

export const BAND: Record<SaathiKind, string> = { rifle: '#ffffff', marksman: '#f1c40f', gunner: '#e67e22', medic: '#e74c3c' };

export function drawEnemy(c: Ctx, kind: EnemyKind, x: number, y: number, face: number, hpFrac: number, aiming: boolean, shielded: boolean): void {
  const r = ENEMIES[kind].radius;
  if (kind !== 'bunker') disc(c, x + 2, y + (kind === 'drone' ? 16 : 4), r * (kind === 'drone' ? 0.8 : 1), 'rgba(0,0,0,0.18)');
  turned(c, x, y, face, () => {
    switch (kind) {
      case 'sipahi':
        line(c, 3, 5, 20, 5, PAL.gun, 3);
        box(c, 9, 2, 7, 6, PAL.foeDark, PAL.gun, 1);
        disc(c, 0, 0, r, PAL.foe, PAL.foeDark);
        disc(c, 1, 0, 6.5, PAL.foeDark);
        line(c, 7, -4, 7, 4, PAL.foeDark, 3);
        break;
      case 'tez':
        line(c, 6, -4, 19, -9, PAL.gun, 4);
        line(c, 10, -6, 19, -9, PAL.foeSteel, 2);
        disc(c, 0, 0, r, PAL.foeFast, PAL.foeDark);
        disc(c, 2, 0, 5.5, PAL.foeDark);
        line(c, -4, -6, -4, 6, PAL.red, 2.5);
        break;
      case 'bhaari':
        line(c, 4, 8, 26, 8, PAL.gun, 5);
        box(c, 13, 3, 9, 10, PAL.foeHeavy, PAL.ink, 2);
        disc(c, 0, 0, r, PAL.foeHeavy, PAL.ink, 3);
        for (const side of [-1, 1]) box(c, -7, side * 14 - 4, 16, 8, PAL.foeHeavy, PAL.ink, 3);
        disc(c, 0, 0, r - 6, PAL.foe);
        disc(c, 3, 0, 7, PAL.ink);
        break;
      case 'sniper': line(c, 2, 4, 30, 4, PAL.gun, 2.5); disc(c, 0, 0, r, PAL.foeSniper, PAL.foeDark); disc(c, 1, 0, 6, PAL.foeCap); break;
      case 'top': box(c, -4, -5, 26, 10, PAL.foeGun, PAL.ink, 3); disc(c, -8, -9, 6, PAL.foe, PAL.foeDark); disc(c, -8, 9, 6, PAL.foe, PAL.foeDark); disc(c, 0, 0, 8, PAL.ink); break;
      case 'drone':
        line(c, -9, -9, 9, 9, PAL.ink, 3);
        line(c, -9, 9, 9, -9, PAL.ink, 3);
        for (const [dx, dy] of [[-9, -9], [9, 9], [-9, 9], [9, -9]] as const) disc(c, dx, dy, 5, PAL.foeRotor, PAL.ink, 1);
        disc(c, 0, 0, aiming ? 7 : 5, aiming ? PAL.foeLamp : PAL.foeHeavy, PAL.ink, 2);
        break;
      case 'bunker':
        for (let i = 0; i < 12; i++) { const a = (i / 12) * Math.PI * 2; disc(c, Math.cos(a) * r, Math.sin(a) * r, 9, PAL.bag, PAL.bagDark, 1.5); }
        disc(c, 0, 0, r - 5, PAL.foeDark); box(c, r - 16, -9, 14, 18, PAL.ink); line(c, r - 6, 0, r + 22, 0, PAL.gun, 6);
        box(c, r + 14, -5, 8, 10, PAL.gun, PAL.ink, 2);
        break;
      case 'boss': line(c, 6, 10, 34, 10, PAL.gun, 5); disc(c, 0, 0, r, PAL.foeBoss, PAL.ink, 3); disc(c, 0, 0, r - 8, PAL.foe); disc(c, 4, 0, 11, PAL.foeBeret, PAL.ink, 2); box(c, -18, -20, 9, 5, PAL.josh); box(c, -18, 15, 9, 5, PAL.josh); break;
    }
  });
  if (shielded) { c.setLineDash([6, 6]); disc(c, x, y, r + 12, 'transparent', PAL.foeShield, 3); c.setLineDash([]); }
  if (hpFrac < 1 && (kind === 'bunker' || kind === 'boss' || kind === 'bhaari' || kind === 'top')) {
    box(c, x - r, y - r - 12, r * 2, 5, 'rgba(0,0,0,0.45)'); box(c, x - r, y - r - 12, r * 2 * Math.max(0, hpFrac), 5, PAL.red);
  }
}

// Reuse each turn in both coils and across every wire patch.
const wireTurn = Array.from({ length: 12 }, (_, i) => {
  const a = i * Math.PI / 6;
  return { x: -.2 * Math.cos(a), y: .42 * Math.sin(a) + .085 * Math.cos(a) };
});

function contactShadow(c: Ctx, x: number, y: number, r: number): void {
  disc(c, x + 5, y + 7, r, 'rgba(0,0,0,0.15)');
}

export function drawObstacle(c: Ctx, kind: ObstacleKind, x: number, y: number, r: number): void {
  if (SOLID[kind]) contactShadow(c, x, y, r);
  const seed = Math.round(x * 7 + y * 13);
  switch (kind) {
    case 'rock': {
      c.beginPath();
      for (let i = 0; i < 9; i++) { const a = (i / 9) * Math.PI * 2; const rr = r * (0.84 + 0.2 * hash(seed, i)); const px = x + Math.cos(a) * rr, py = y + Math.sin(a) * rr; if (i === 0) c.moveTo(px, py); else c.lineTo(px, py); }
      c.closePath(); c.fillStyle = PAL.rock; c.fill(); c.lineWidth = 2.5; c.strokeStyle = PAL.rockDark; c.stroke();
      disc(c, x - r * 0.25, y - r * 0.3, r * 0.42, PAL.rockLight); disc(c, x + r * 0.2, y - r * 0.55, r * 0.3, PAL.snow);
      break;
    }
    case 'sandbag':
      for (const [dx, dy, width] of [[0, -.64, .53], [-.45, -.26, .49], [.45, -.26, .49],
        [-.44, .21, .51], [.44, .21, .51], [0, .64, .59]] as const) {
        c.beginPath();
        c.ellipse(x + dx * r, y + dy * r, r * width, r * .33, 0, 0, Math.PI * 2);
        c.fillStyle = PAL.bag; c.fill(); c.lineWidth = 1.5; c.strokeStyle = PAL.bagDark; c.stroke();
      }
      break;
    case 'post': {
      const a = r * .83;
      box(c, x - a, y - a, a * 2, a * 2, PAL.snowDeep, PAL.wood, a * .47);
      box(c, x - a * .76, y - a, a * 1.52, a * .25, PAL.wood, undefined, 3);
      box(c, x - a, y - a * .76, a * .25, a * 1.52, PAL.wood, undefined, 3);
      box(c, x + a * .75, y - a * .76, a * .25, a, PAL.wood, undefined, 3);
      box(c, x - a * .25, y + a * .75, a, a * .25, PAL.wood, undefined, 3);
      disc(c, x + a * .27, y + a * .17, a * .31, PAL.burnt);
      break;
    }
    case 'truck':
      box(c, x - r * .93, y - r * .6, r * 1.86, r * 1.2, PAL.burnt, PAL.ink, r * .29);
      box(c, x + r * .29, y - r * .51, r * .55, r * 1.02, '#3d3632', undefined, r * .17);
      for (const dx of [-.51, .51]) for (const dy of [-.62, .62]) {
        box(c, x + (dx - .19) * r, y + (dy - .13) * r, .38 * r, .26 * r, PAL.ink, undefined, r * .07);
      }
      disc(c, x - r * .3, y, r * .22, '#544a44');
      break;
    case 'wire':
      for (const dx of [-.7, 0, .7]) {
        const at = x + dx * r;
        for (const sign of [-1, 1]) line(c, at - 5, y - 8 * sign, at + 5, y + 8 * sign, PAL.wood, 3.5);
      }
      for (const sign of [-1, 1]) {
        c.beginPath();
        for (let i = 0; i <= 72; i++) {
          const turn = wireTurn[i % 12]!;
          const xx = x + r * (.8 * (i / 36 - 1) + turn.x);
          const yy = y + r * (sign * .26 + turn.y);
          if (i) c.lineTo(xx, yy); else c.moveTo(xx, yy);
        }
        c.strokeStyle = PAL.ink; c.lineWidth = 3.5; c.stroke();
        c.strokeStyle = PAL.rockLight; c.lineWidth = 1.5; c.stroke();
      }
      break;
    case 'ice':
      c.beginPath(); c.ellipse(x, y, r, r * .9, 0, 0, Math.PI * 2);
      c.fillStyle = PAL.ice; c.fill(); c.lineWidth = 2; c.strokeStyle = 'rgba(255,255,255,0.8)'; c.stroke();
      line(c, x - r * .4, y - r * .2, x - r * .1, y - r * .45, PAL.white, 3);
      for (const side of [-1, 1]) {
        const at = x + r * side * (.17 + .18 * hash(seed, side)), top = y + r * (side > 0 ? -.1 : .45);
        line(c, at - r * .18, top, at + r * .15, top - r * .23, PAL.white, 2.4);
      }
      break;
  }
}

export function drawPickup(c: Ctx, kind: PickupKind, x: number, y: number, t: number): void {
  if (kind === 'josh') { turned(c, x, y, Math.PI / 4, () => box(c, -4, -4, 8, 8, PAL.josh, '#b9770e')); return; }
  const { lift, radius } = crateBob(t, x);
  disc(c, x, y + 6, radius, 'rgba(0,0,0,0.16)');
  drawPickupIcon(c, kind, x, y - lift);
}

// ---- effects that only the screen cares about (the rules never read these) ----
type Decal = { x: number; y: number; r: number; age: number; seed: number };
type Spark = { x: number; y: number; vx: number; vy: number; life: number; color: string; r: number };
type PowerPickup = Exclude<PickupKind, 'josh'>;
type PickupLabel = { key: `power.${PowerPickup}`; age: number; colour: string };
type Plane = { center: Vec; angle: number; age: number };
export type Fx = {
  blood: boolean; decals: Decal[]; sparks: Spark[]; booms: { x: number; y: number; r: number; age: number }[];
  rails: { a: Vec; b: Vec; age: number; side: 'us' | 'them' }[]; shake: number; hurt: number;
  radio: { key: string; age: number } | null; pickup: PickupLabel | null; plane: Plane | null; n: number;
};
export const fxNew = (blood = true): Fx => ({ blood, decals: [], sparks: [], booms: [], rails: [], shake: 0, hurt: 0, radio: null, pickup: null, plane: null, n: 0 });

const RADIO_TICKS = 4 / DT;
const PICKUP_COLOURS: Record<PowerPickup, string> = {
  gussa: '#ffab75', goli: '#ffd27c', roshni: '#fff2c2', tiranga: '#54bc74', hawai: '#69c6ff', dawai: '#80dcb2',
};

function pickupBurst(fx: Fx, kind: PowerPickup, pos: Readonly<Vec>): void {
  const turn = hash(fx.n, 0);
  for (let i = 0; i < 16; i++) {
    const angle = (i / 16 + turn) * Math.PI * 2;
    const dx = Math.cos(angle), dy = Math.sin(angle);
    const speed = 100 + hash(i, fx.n) * 45;
    fx.sparks.push({
      x: pos.x + 13 * dx, y: pos.y + 13 * dy, vx: dx * speed, vy: dy * speed,
      life: 0.43, color: PICKUP_COLOURS[kind], r: 3.8,
    });
  }
  fx.n++;
}

function strikePlane(blasts: readonly Readonly<Blast>[]): Plane | null {
  const fresh = blasts.filter(blast => blast.tag === 'hawai' && blast.fuse === blast.total);
  const start = fresh.at(-POWERS.hawai.blasts)?.pos;
  const end = fresh.at(-1)?.pos;
  if (!start || !end) return null;
  return {
    center: { x: (start.x + end.x) / 2, y: (start.y + end.y) / 2 },
    angle: Math.atan2(end.y - start.y, end.x - start.x), age: 0,
  };
}

function drawPlaneShadow(c: Ctx, plane: Plane, cam: Vec): void {
  const point = planePos(plane.center, plane.angle, plane.age);
  if (!point) return;
  turned(c, point.x - cam.x, point.y - cam.y, plane.angle, () => {
    c.beginPath();
    for (const [x, y] of PLANE_OUTLINE) c.lineTo(x, y);
    c.closePath();
    c.fillStyle = 'rgba(14, 27, 32, .38)';
    c.fill();
  });
}

export function drawPickupLabel(c: Ctx, label: PickupLabel, x: number, y: number, lang: (key: string) => string): void {
  const name = lang(label.key);
  c.save();
  c.globalAlpha *= 1 - label.age;
  c.font = '700 24px system-ui, "Noto Sans Devanagari", "Noto Sans", "Inter", sans-serif';
  const width = Math.ceil(c.measureText(name).width) + 24;
  const center = Math.max(width / 2 + 8, Math.min(VIEW.w - width / 2 - 8, x));
  const labelY = y - 26 * label.age;
  box(c, center - width / 2, labelY - 18, width, 36, '#11221eeb', undefined, 7);
  text(c, name, center, labelY, 24, label.colour, 'center', true);
  c.restore();
}

/** Feed one tick of game events into the effects. Pickup events use the soldier's position for their burst. */
export function fxStep(fx: Fx, events: readonly GameEvent[], playerPos?: Readonly<Vec>, blasts?: readonly Readonly<Blast>[]): void {
  if (fx.pickup) {
    const ticks = Math.round(fx.pickup.age / DT) + 1;
    if (ticks >= 1 / DT) fx.pickup = null;
    else fx.pickup.age = ticks * DT;
  }
  if (fx.plane) {
    const ticks = Math.round(fx.plane.age / DT) + 1;
    if (ticks > PLANE_SECONDS / DT) fx.plane = null;
    else fx.plane.age = ticks * DT;
  }
  if (fx.radio) {
    const ticks = Math.round(fx.radio.age / DT) + 1;
    if (ticks >= RADIO_TICKS) fx.radio = null;
    else fx.radio.age = ticks * DT;
  }
  for (const e of events) {
    switch (e.type) {
      case 'kill':
        if (fx.blood && e.kind !== 'drone' && e.kind !== 'bunker') {
          fx.decals.push({ x: e.pos.x, y: e.pos.y, r: 9 + ENEMIES[e.kind].radius * 0.7, age: 0, seed: fx.n });
          for (let i = 0; i < 6; i++) { const a = hash(fx.n, i) * Math.PI * 2, s = 40 + hash(i, fx.n) * 110; fx.sparks.push({ x: e.pos.x, y: e.pos.y, vx: Math.cos(a) * s, vy: Math.sin(a) * s, life: 0.35, color: PAL.blood, r: 2.6 }); }
        } else for (let i = 0; i < 6; i++) { const a = hash(fx.n, i) * Math.PI * 2; fx.sparks.push({ x: e.pos.x, y: e.pos.y, vx: Math.cos(a) * 90, vy: Math.sin(a) * 90, life: 0.3, color: '#555', r: 2.5 }); }
        fx.n++;
        break;
      case 'boom': fx.booms.push({ x: e.pos.x, y: e.pos.y, r: e.r, age: 0 }); fx.shake = Math.max(fx.shake, e.r > 100 ? 9 : 5); break;
      case 'rail': fx.rails.push({ a: e.a, b: e.b, age: 0, side: e.side }); break;
      case 'hurt': fx.hurt = 0.35; fx.shake = Math.max(fx.shake, 4); break;
      case 'radio': fx.radio = { key: e.key, age: 0 }; break;
      case 'pickup':
        if (e.kind !== 'josh') {
          fx.pickup = { key: `power.${e.kind}`, age: 0, colour: PICKUP_COLOURS[e.kind] };
          if (playerPos) pickupBurst(fx, e.kind, playerPos);
        }
        if (e.kind === 'hawai' && blasts) fx.plane = strikePlane(blasts);
        break;
      default: break;
    }
  }
  for (const d of fx.decals) d.age += DT;
  for (const s of fx.sparks) { s.x += s.vx * DT; s.y += s.vy * DT; s.life -= DT; }
  for (const b of fx.booms) b.age += DT;
  for (const r of fx.rails) r.age += DT;
  fx.decals = fx.decals.filter((d) => d.age < 25).slice(-220);
  fx.sparks = fx.sparks.filter((s) => s.life > 0);
  fx.booms = fx.booms.filter((b) => b.age < 0.4);
  fx.rails = fx.rails.filter((r) => r.age < 0.18);
  fx.shake *= 0.85; fx.hurt = Math.max(0, fx.hurt - DT);
}

function ground(c: Ctx, w: World, cam: Vec): void {
  box(c, 0, 0, VIEW.w, VIEW.h, PAL.voidBlue);
  const { w: W, h: H } = w.m.size;
  box(c, -cam.x, -cam.y, W, H, PAL.snow);
  c.save(); c.beginPath(); c.rect(-cam.x, -cam.y, W, H); c.clip();
  const T = 160;
  for (let gx = Math.floor(cam.x / T) - 1; gx <= Math.floor((cam.x + VIEW.w) / T) + 1; gx++) {
    for (let gy = Math.floor(cam.y / T) - 1; gy <= Math.floor((cam.y + VIEW.h) / T) + 1; gy++) {
      const h1 = hash(gx, gy), h2 = hash(gy, gx + 99);
      disc(c, gx * T + h1 * T - cam.x, gy * T + h2 * T - cam.y, 40 + h1 * 60, h2 > 0.5 ? PAL.snowShade : '#f2f6f9');
      if (h1 > 0.72) disc(c, gx * T + h2 * T - cam.x, gy * T + h1 * T - cam.y, 4 + h2 * 5, PAL.snowDeep);
    }
  }
  c.restore();
  c.lineWidth = 6; c.strokeStyle = PAL.rockDark; c.strokeRect(-cam.x, -cam.y, W, H);
}

function goalMarks(c: Ctx, w: World, cam: Vec, t: number): void {
  const o = w.m.objective;
  const ring = (x: number, y: number, r: number, frac: number, color: string): void => {
    c.setLineDash([10, 8]); disc(c, x - cam.x, y - cam.y, r, 'rgba(39,174,96,0.10)', color, 3); c.setLineDash([]);
    if (frac > 0) { c.beginPath(); c.arc(x - cam.x, y - cam.y, r - 8, -Math.PI / 2, -Math.PI / 2 + frac * Math.PI * 2); c.lineWidth = 7; c.strokeStyle = PAL.green; c.stroke(); }
  };
  if (o.kind === 'deliver') o.stops.forEach((s, i) => { if (i >= w.goal.step) ring(s.x, s.y, STOP_R, i === w.goal.step ? w.goal.hold / o.holdSeconds : 0, PAL.green); });
  if (o.kind === 'rescue') {
    ring(o.base.x, o.base.y, 50, 0, PAL.green);
    o.casualties.forEach((s, i) => { if (i * 2 >= w.goal.step) { ring(s.x, s.y, STOP_R, i * 2 === w.goal.step ? w.goal.hold / o.liftSeconds : 0, PAL.red); drawSoldier(c, s.x - cam.x, s.y - cam.y, 0.4, BAND.rifle, false); } });
  }
  if (o.kind === 'hold') { const z = o.zone; c.setLineDash([14, 10]); c.lineWidth = 4; c.strokeStyle = w.goal.outside > 0 && Math.floor(t * 6) % 2 === 0 ? PAL.red : PAL.green; c.strokeRect(z.x - cam.x, z.y - cam.y, z.w, z.h); c.setLineDash([]); }
  if (o.kind === 'climb') {
    const y = o.summitY - cam.y;
    line(c, -cam.x, y, w.m.size.w - cam.x, y, PAL.green, 5);
    // Match the two peaks on the approach cue. The summit is a boundary,
    // never a collectible or a flag on the ground.
    if (y >= summitClearance) for (let x = (w.m.size.w / 2) % 160 - cam.x; x < VIEW.w + 25; x += 160) {
      line(c, x - 19, y, x - 8, y - 13, PAL.green, 4);
      line(c, x - 8, y - 13, x - 3, y - 8, PAL.green, 4);
      line(c, x - 3, y - 8, x + 5, y - 17, PAL.green, 4);
      line(c, x + 5, y - 17, x + 20, y, PAL.green, 4);
    }
  }
}

/** Draw one whole frame of the game at 720 x 1280. */
export function drawWorld(
  c: Ctx, w: World, fx: Fx, lang: (key: string) => string, stick: Stick | null = null, showHud = true, uniform?: SoldierLook,
): void {
  const t = w.tick * DT;
  const cam = camera(w);
  c.save();
  if (fx.shake > 0.5) c.translate((hash(w.tick, 1) - 0.5) * fx.shake, (hash(w.tick, 2) - 0.5) * fx.shake);
  ground(c, w, cam);
  for (const o of w.m.obstacles) if (o.kind === 'ice') drawObstacle(c, o.kind, o.pos.x - cam.x, o.pos.y - cam.y, o.r);
  for (const d of fx.decals) { // blood stains under everything that walks
    c.globalAlpha = Math.max(0, 0.75 * (1 - d.age / 25));
    disc(c, d.x - cam.x, d.y - cam.y, d.r, PAL.bloodDark);
    for (let i = 0; i < 4; i++) disc(c, d.x - cam.x + (hash(d.seed, i) - 0.5) * d.r * 2.4, d.y - cam.y + (hash(i, d.seed) - 0.5) * d.r * 2.4, d.r * (0.25 + 0.3 * hash(d.seed + i, 7)), PAL.blood);
    c.globalAlpha = 1;
  }
  goalMarks(c, w, cam, t);
  for (const o of w.m.obstacles) if (o.kind !== 'ice') drawObstacle(c, o.kind, o.pos.x - cam.x, o.pos.y - cam.y, o.r);
  for (const k of w.pickups) drawPickup(c, k.kind, k.pos.x - cam.x, k.pos.y - cam.y, t);

  if (fx.plane) drawPlaneShadow(c, fx.plane, cam);
  for (const b of w.blasts) { // warning circles: red = theirs (run), amber = ours
    const x = b.pos.x - cam.x, y = b.pos.y - cam.y, f = warnFill(b);
    if (b.side === 'them') disc(c, x, y, b.r, 'transparent', PAL.ink, 6);
    disc(c, x, y, b.r, b.side === 'them' ? 'rgba(214,48,49,0.13)' : 'rgba(243,156,18,0.10)', b.side === 'them' ? PAL.warn : PAL.ours, b.side === 'them' ? 3 : 1.5);
    disc(c, x, y, b.r * f, b.side === 'them' ? 'rgba(214,48,49,0.30)' : 'rgba(243,156,18,0.18)');
  }
  const see = vision(w);
  const shielded = bossShielded(w);
  for (const e of w.enemies) {
    if (isHidden(w, e, see)) continue;
    if (e.aimAt) {
      const a = Math.atan2(e.aimAt.y - e.pos.y, e.aimAt.x - e.pos.x);
      const x = e.pos.x - cam.x, y = e.pos.y - cam.y;
      c.setLineDash([15, 9]);
      line(c, x, y, x + Math.cos(a) * 560, y + Math.sin(a) * 560, PAL.warn, 3);
      c.setLineDash([]);
    }
    drawEnemy(c, e.kind, e.pos.x - cam.x, e.pos.y - cam.y, e.face, e.hp / e.maxHp, e.aimT > 0, e.kind === 'boss' && shielded);
  }
  for (const s of squadOrder(w.saathi)) {
    drawSoldier(c, s.pos.x - cam.x, s.pos.y - cam.y, w.p.face, BAND[s.kind], false, uniform);
  }
  const p = w.p;
  const bay = p.weapons.bayonet;
  const orbit = WEAPONS.bayonet.levels[bay - 1];
  if (orbit) for (let k = 0; k < orbit.count; k++) {
    const a = p.orbit + (k * 2 * Math.PI) / orbit.count;
    const x = p.pos.x - cam.x + Math.cos(a) * orbit.area;
    const y = p.pos.y - cam.y + Math.sin(a) * orbit.area;
    turned(c, x, y, a + Math.PI / 2, () => {
      const guard = -BLADE_R + 8;
      line(c, -BLADE_R, 0, BLADE_R, 0, PAL.voidBlue, 7);
      line(c, guard, 0, BLADE_R, 0, PAL.snowShade, 4);
      line(c, -BLADE_R, 0, guard, 0, PAL.wood, 6);
      line(c, guard, -4, guard, 4, PAL.gun, 2);
    });
  }
  if (p.gussa > 0) disc(c, p.pos.x - cam.x, p.pos.y - cam.y, PLAYER.r + 9, 'rgba(214,48,49,0.20)', PAL.red, 2);
  if (p.tiranga > 0) disc(c, p.pos.x - cam.x, p.pos.y - cam.y, PLAYER.r + 13, 'rgba(255,153,51,0.0)', PAL.saffron, 2.5);
  drawSoldier(c, p.pos.x - cam.x, p.pos.y - cam.y, p.face, null, p.carrying > 0, uniform, gearOf(p));
  for (const s of w.shots) {
    const x = s.pos.x - cam.x, y = s.pos.y - cam.y;
    if (s.side === 'rock') {
      c.beginPath();
      c.ellipse(x, y + 14, s.r, s.r * 0.5, 0, 0, Math.PI * 2);
      c.fillStyle = 'rgba(0,0,0,0.25)';
      c.fill();
      disc(c, x, y, s.r, PAL.rockDark, PAL.ink);
      disc(c, x - 6, y - 7, s.r * 0.4, PAL.rock);
    }
    else if (s.side === 'us') { line(c, x, y, x - s.vel.x * 0.034, y - s.vel.y * 0.034, '#f39c12', 5); line(c, x, y, x - s.vel.x * 0.02, y - s.vel.y * 0.02, '#fff7cc', 2.5); }
    else { disc(c, x, y, 5.5, PAL.red, '#5e0f0f', 1.5); }
  }
  for (const r of fx.rails) { c.globalAlpha = 1 - r.age / 0.18; line(c, r.a.x - cam.x, r.a.y - cam.y, r.b.x - cam.x, r.b.y - cam.y, r.side === 'us' ? PAL.rail : PAL.red, 4); c.globalAlpha = 1; }
  for (const s of fx.sparks) disc(c, s.x - cam.x, s.y - cam.y, s.r, s.color);
  for (const b of fx.booms) { const f = b.age / 0.4; c.globalAlpha = 1 - f; disc(c, b.x - cam.x, b.y - cam.y, b.r * (0.5 + 0.5 * f), '#f6b93b'); disc(c, b.x - cam.x, b.y - cam.y, b.r * 0.4 * (1 - f), PAL.white); c.globalAlpha = 1; }
  if (fx.pickup) drawPickupLabel(c, fx.pickup, p.pos.x - cam.x, p.pos.y - cam.y - 58, lang);

  const shade = darkness(w, see);
  if (shade.radius !== null) {
    const x = p.pos.x - cam.x, y = p.pos.y - cam.y;
    const g = c.createRadialGradient(x, y, shade.radius * 0.55, x, y, shade.radius * 1.15);
    g.addColorStop(0, 'rgba(0,0,0,0)');
    g.addColorStop(1, shade.kind === 'night' ? PAL.night : 'rgba(235,242,247,0.93)');
    c.fillStyle = g; c.fillRect(-20, -20, VIEW.w + 40, VIEW.h + 40);
  } else if (shade.kind === 'flare') {
    const warmth = tintAlpha(Math.max(w.goal.flare, p.reveal));
    box(c, -20, -20, VIEW.w + 40, VIEW.h + 40, `rgba(255,240,200,${warmth})`);
  }
  if (w.m.modifiers.blizzard) for (let i = 0; i < 70; i++) {
    const { x, y } = streak(i, w.tick);
    line(c, x, y, x - 10, y - 14, 'rgba(255,255,255,0.85)', 2);
  }
  c.restore();
  if (fx.hurt > 0) { const g = c.createRadialGradient(360, 640, 380, 360, 640, 760); g.addColorStop(0, 'rgba(214,48,49,0)'); g.addColorStop(1, `rgba(214,48,49,${0.55 * (fx.hurt / 0.35)})`); c.fillStyle = g; c.fillRect(0, 0, VIEW.w, VIEW.h); }
  if (showHud) {
    const radioTop = radioTopFor(w.p.pos.y - cam.y, fx.radio !== null);
    if (stick) drawStick(c, stick, radioTop);
    for (const arrow of arrowList(w, radioTop)) drawHudArrow(c, arrow);
    drawHud(c, w, fx, lang, radioTop);
  }
}
