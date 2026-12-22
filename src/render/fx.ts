import { clamp } from '../core/geom.ts';
import { DT, POWERS, VIEW } from '../core/data/arsenal.ts';
import { ENEMIES } from '../core/data/enemies.ts';
import { bossShielded } from '../core/foes.ts';
import type { Blast, Enemy, EnemyKind, GameEvent, PickupKind, Vec, World } from '../core/types.ts';
import { FALL_SECONDS } from './anim.ts';
import { PLANE_SECONDS } from './hudmath.ts';
import { disc, hash, line, PAL, type Ctx } from './paint.ts';

// ---- effects that only the screen cares about (the rules never read these) ----
type EnemyHit = { seen: number; hp: number; tick: number; dx: number; dy: number };
type Fall = { kind: EnemyKind; pos: Readonly<Vec>; age: number };
type Decal = { x: number; y: number; r: number; age: number; seed: number };
type Spark = { x: number; y: number; vx: number; vy: number; life: number; color: string; r: number };
type EffectLimits = Readonly<{ maxDecals?: number; maxSparks?: number }>;
type PowerPickup = Exclude<PickupKind, 'josh'>;
export type PickupLabel = { key: `power.${PowerPickup}`; age: number; colour: string };
export type Plane = { center: Vec; angle: number; age: number };
export type Fx = {
  blood: boolean; decals: Decal[]; sparks: Spark[]; nextSpark: number; booms: { x: number; y: number; r: number; age: number }[];
  rails: { a: Vec; b: Vec; age: number; side: 'us' | 'them' }[]; shake: number; shakeOn: boolean; hurt: number;
  radio: { key: string; age: number } | null; pickup: PickupLabel | null; plane: Plane | null; n: number; wasShielded: boolean;
  walk: { x: number; y: number; moving: boolean } | null; fireAge: number;
  enemyHits: Map<number, EnemyHit>; falls: Fall[]; maxDecals: number; maxSparks: number;
};
const emptySpark = (): Spark => ({ x: 0, y: 0, vx: 0, vy: 0, life: 0, color: '', r: 0 });
export function fxNew(blood = true, limits: EffectLimits = {}): Fx {
  const maxSparks = effectLimit(limits.maxSparks, SPARK_CAP);
  return {
    blood, decals: [], maxDecals: effectLimit(limits.maxDecals, STAIN_CAP), maxSparks, nextSpark: 0,
    sparks: Array.from({ length: maxSparks }, emptySpark),
    booms: [], rails: [], shake: 0, shakeOn: true, hurt: 0, radio: null, pickup: null, plane: null, n: 0,
    wasShielded: false, walk: null, fireAge: Infinity, enemyHits: new Map(), falls: [],
  };
}

function writeSpark(fx: Fx, x: number, y: number, vx: number, vy: number, life: number, r: number, color: string): void {
  if (!fx.maxSparks) return;
  const s = fx.sparks[fx.nextSpark]!;
  fx.nextSpark = (fx.nextSpark + 1) % fx.sparks.length;
  s.x = x;
  s.y = y;
  s.vx = vx;
  s.vy = vy;
  s.life = life;
  s.r = r;
  s.color = color;
}

type BloodRecipe = { readonly spray: number; readonly stain: number };
const bloodFor = (kind: EnemyKind): BloodRecipe => ({ spray: 6, stain: 9 + ENEMIES[kind].radius * 0.7 });

export const BLOOD: Readonly<Record<EnemyKind, BloodRecipe | null>> = {
  sipahi: bloodFor('sipahi'),
  tez: bloodFor('tez'),
  bhaari: bloodFor('bhaari'),
  bunker: null,
  sniper: bloodFor('sniper'),
  top: bloodFor('top'),
  drone: null,
  boss: bloodFor('boss'),
};

const FALL_CAP = 40;
const STAIN_CAP = 220;
const SPARK_CAP = 300;
const STAIN_SECONDS = 25;
const BOOM_SECONDS = 0.4;
const BOOM_CAP = 60;
export const RAIL_SECONDS = 0.18;
const RAIL_CAP = 40;
const BLAST_SHAKE = 5;
const BIG_BLAST_SHAKE = 9;
const HIT_SHAKE = 4;
const METAL_SPARK = '#555';
const HURT_SECONDS = 0.35;
const HURT_RESTART_SECONDS = 0.34;
const RADIO_TICKS = 4 / DT;
const PICKUP_COLOURS: Record<PowerPickup, string> = {
  gussa: '#ffab75', goli: '#ffd27c', roshni: '#fff2c2', tiranga: '#54bc74', hawai: '#69c6ff', dawai: '#80dcb2',
};

function effectLimit(value: number | undefined, highest: number): number {
  return value === undefined || !Number.isFinite(value) ? highest : clamp(Math.floor(value), 0, highest);
}

/** Refit the particle pool only when changing quality, keeping its newest entries. */
export function setFxLimits(fx: Fx, limits: EffectLimits): void {
  if (limits.maxDecals !== undefined) {
    fx.maxDecals = effectLimit(limits.maxDecals, STAIN_CAP);
    if (fx.decals.length > fx.maxDecals) fx.decals.splice(0, fx.decals.length - fx.maxDecals);
  }
  if (limits.maxSparks === undefined) return;
  const size = effectLimit(limits.maxSparks, SPARK_CAP);
  const before = fx.sparks;
  if (size === before.length) return;
  const keep = Math.min(size, before.length);
  const begin = fx.nextSpark + before.length - keep;
  fx.sparks = Array.from({ length: size }, (_, index) => index < keep
    ? before[(begin + index) % before.length]! : emptySpark());
  fx.maxSparks = size;
  fx.nextSpark = size ? keep % size : 0;
}

function burstRing(fx: Fx, pos: Readonly<Vec>, count: number, colour: string): void {
  const turn = hash(fx.n, 0);
  for (let i = 0; i < count; i++) {
    const angle = (i / count + turn) * Math.PI * 2;
    const dx = Math.cos(angle), dy = Math.sin(angle);
    const speed = 100 + hash(i, fx.n) * 45;
    writeSpark(fx, pos.x + 13 * dx, pos.y + 13 * dy, dx * speed, dy * speed, .43, 3.8, colour);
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

/** Feed one tick of game events into the effects. Pickup and level-up bursts use the soldier's position. */
export function fxStep(fx: Fx, events: readonly GameEvent[], playerPos?: Readonly<Vec>, blasts?: readonly Readonly<Blast>[]): void {
  fx.fireAge += DT;
  for (const b of fx.booms) b.age += DT;
  fx.shake = fx.shakeOn ? fx.shake * 0.85 : 0;
  fx.hurt = Math.max(0, fx.hurt - DT);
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
  let remainingFalls = 0;
  for (const fall of fx.falls) {
    fall.age += DT;
    if (fall.age < FALL_SECONDS) fx.falls[remainingFalls++] = fall;
  }
  fx.falls.length = remainingFalls;
  for (const rail of fx.rails) rail.age += DT;
  for (const e of events) {
    switch (e.type) {
      case 'kill': {
        if (fx.falls.length === FALL_CAP) fx.falls.shift();
        fx.falls.push({ kind: e.kind, pos: e.pos, age: 0 });
        const blood = fx.blood ? BLOOD[e.kind] : null;
        if (blood && fx.maxDecals > 0) fx.decals.push({ x: e.pos.x, y: e.pos.y, r: blood.stain, age: 0, seed: fx.n });
        const count = blood?.spray ?? 6;
        for (let i = 0; i < count; i++) {
          const angle = hash(fx.n, i) * Math.PI * 2;
          const speed = blood ? 40 + hash(i, fx.n) * 110 : 90;
          writeSpark(fx, e.pos.x, e.pos.y, Math.cos(angle) * speed, Math.sin(angle) * speed,
            blood ? .35 : .3, blood ? 2.6 : 2.5, blood ? PAL.blood : METAL_SPARK);
        }
        fx.n++;
        break;
      }
      case 'boom':
        fx.booms.push({ x: e.pos.x, y: e.pos.y, r: e.r, age: 0 });
        if (fx.shakeOn) fx.shake = Math.max(fx.shake, e.r > 100 ? BIG_BLAST_SHAKE : BLAST_SHAKE);
        break;
      case 'fire': fx.fireAge = 0; break;
      case 'rail': fx.rails.push({ a: e.a, b: e.b, age: 0, side: e.side }); break;
      case 'hurt':
        if (HURT_SECONDS - fx.hurt >= HURT_RESTART_SECONDS) fx.hurt = HURT_SECONDS;
        if (fx.shakeOn) fx.shake = Math.max(fx.shake, HIT_SHAKE);
        break;
      case 'levelup':
        if (playerPos) burstRing(fx, playerPos, 16, PAL.josh);
        break;
      case 'radio': fx.radio = { key: e.key, age: 0 }; break;
      case 'pickup':
        if (e.kind !== 'josh') {
          fx.pickup = { key: `power.${e.kind}`, age: 0, colour: PICKUP_COLOURS[e.kind] };
          if (playerPos) burstRing(fx, playerPos, 16, PICKUP_COLOURS[e.kind]);
        }
        if (e.kind === 'hawai' && blasts) fx.plane = strikePlane(blasts);
        break;
      default: break;
    }
  }
  let visibleDecals = 0;
  for (const d of fx.decals) {
    d.age += DT;
    if (d.age < STAIN_SECONDS) fx.decals[visibleDecals++] = d;
  }
  fx.decals.length = visibleDecals;
  if (visibleDecals > fx.maxDecals) fx.decals.splice(0, visibleDecals - fx.maxDecals);
  for (const s of fx.sparks) if (s.life > 0) { s.x += s.vx * DT; s.y += s.vy * DT; s.life -= DT; }
  fx.booms = fx.booms.filter((b) => b.age < BOOM_SECONDS - Number.EPSILON);
  if (fx.booms.length > BOOM_CAP) fx.booms.splice(0, fx.booms.length - BOOM_CAP);
  fx.rails = fx.rails.filter((r) => r.age < RAIL_SECONDS);
  if (fx.rails.length > RAIL_CAP) fx.rails.splice(0, fx.rails.length - RAIL_CAP);
}

export function fxWatch(fx: Fx, w: World): void {
  const { x, y } = w.p.pos;
  if (fx.walk) {
    fx.walk.moving = x !== fx.walk.x || y !== fx.walk.y;
    fx.walk.x = x;
    fx.walk.y = y;
  } else {
    fx.walk = { x, y, moving: false };
  }

  let boss: Enemy | undefined;
  for (const enemy of w.enemies) {
    if (enemy.hp <= 0) continue;
    if (enemy.kind === 'boss') boss ??= enemy;
    let hit = fx.enemyHits.get(enemy.id);
    if (!hit) {
      hit = { seen: w.tick, hp: enemy.maxHp, tick: -Infinity, dx: 0, dy: 0 };
      fx.enemyHits.set(enemy.id, hit);
    }
    if (enemy.hp < hit.hp) {
      const dx = enemy.pos.x - x, dy = enemy.pos.y - y;
      const length = Math.hypot(dx, dy) || 1;
      hit.tick = w.tick;
      hit.dx = dx / length;
      hit.dy = dy / length;
    }
    hit.seen = w.tick;
    hit.hp = enemy.hp;
  }
  for (const [id, hit] of fx.enemyHits) if (hit.seen !== w.tick) fx.enemyHits.delete(id);
  const shielded = boss !== undefined && bossShielded(w);
  if (boss && fx.wasShielded && !shielded) burstRing(fx, boss.pos, 24, METAL_SPARK);
  fx.wasShielded = shielded;
}

export function stainAlpha(age: number): number {
  return Math.max(0, 0.75 * (1 - age / STAIN_SECONDS));
}

export function drawStains(c: Ctx, fx: Fx, cam: Vec): void {
  for (const d of fx.decals) {
    const x = d.x - cam.x, y = d.y - cam.y;
    // The furthest fleck reaches 1.75 radii. Include room for screen shake.
    const reach = 1.75 * d.r + 5;
    if (x < -reach || y < -reach || x > VIEW.w + reach || y > VIEW.h + reach) continue;
    c.globalAlpha = stainAlpha(d.age);
    disc(c, x, y, d.r, PAL.bloodDark);
    // A single translucent fill keeps intersecting flecks from accumulating opacity.
    c.beginPath();
    for (let i = 0; i < 4; i++) {
      const dx = (hash(d.seed, i) - .5) * d.r * 2.4, dy = (hash(i, d.seed) - .5) * d.r * 2.4;
      const r = d.r * (.25 + .3 * hash(d.seed + i, 7));
      c.moveTo(x + dx + r, y + dy);
      c.arc(x + dx, y + dy, r, 0, Math.PI * 2);
    }
    c.fillStyle = PAL.blood;
    c.fill();
  }
  c.globalAlpha = 1;
}

export function boomPose(age: number, radius: number): { disc: number; core: number; alpha: number } {
  const progress = clamp(age / BOOM_SECONDS, 0, 1);
  return { disc: radius * (0.5 + 0.5 * progress), core: radius * 0.4 * (1 - progress), alpha: 1 - progress };
}

export function drawBursts(c: Ctx, fx: Fx, cam: Vec): void {
  for (const r of fx.rails) { c.globalAlpha = 1 - r.age / RAIL_SECONDS; line(c, r.a.x - cam.x, r.a.y - cam.y, r.b.x - cam.x, r.b.y - cam.y, r.side === 'us' ? PAL.rail : '#ff8e80', 4); c.globalAlpha = 1; }
  for (const s of fx.sparks) if (s.life > 0) disc(c, s.x - cam.x, s.y - cam.y, s.r, s.color);
  for (const b of fx.booms) {
    const pose = boomPose(b.age, b.r);
    c.globalAlpha = pose.alpha;
    disc(c, b.x - cam.x, b.y - cam.y, pose.disc, '#f6b93b');
    disc(c, b.x - cam.x, b.y - cam.y, pose.core, PAL.white);
    c.globalAlpha = 1;
  }
}

export function hurtAlpha(hurt: number): number {
  return 0.55 * clamp(hurt / HURT_SECONDS, 0, 1);
}

export function drawHurt(c: Ctx, fx: Fx): void {
  if (fx.hurt <= 0) return;
  const gradient = c.createRadialGradient(360, 640, 380, 360, 640, 760);
  gradient.addColorStop(0, 'rgba(214,48,49,0)');
  gradient.addColorStop(1, `rgba(214,48,49,${hurtAlpha(fx.hurt)})`);
  c.fillStyle = gradient;
  c.fillRect(0, 0, VIEW.w, VIEW.h);
}

export function setBlood(fx: Fx, on: boolean): void {
  fx.blood = on;
  if (on) return;
  fx.decals.length = 0;
  for (const s of fx.sparks) if (s.color === PAL.blood) s.life = 0;
}
