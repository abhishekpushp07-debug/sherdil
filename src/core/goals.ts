// Mission goals, weather and scripted moments, pick-ups.
import { assertNever } from './assert.ts';
import { addBlast } from './combat.ts';
import { DT, PLAYER, POWERS } from './data/arsenal.ts';
import { SOLID } from './data/enemies.ts';
import { angleTo, clamp, dist } from './geom.ts';
import { addJosh } from './levelup.ts';
import { rnd, rndRange } from './rng.ts';
import type { PickupKind, Vec, World } from './types.ts';

/** Radius of a supply stop and of the circle around a casualty. */
export const STOP_R = 90;

const finish = (w: World, won: boolean): void => {
  w.status = won ? 'won' : 'lost';
  w.events.push({ type: 'end', won });
};
const advance = (w: World): void => {
  w.goal.step++;
  w.goal.hold = 0;
  w.events.push({ type: 'goal', step: w.goal.step });
};

export function updateGoal(w: World, t: number): void {
  const p = w.p;
  const g = w.goal;
  const o = w.m.objective;
  switch (o.kind) {
    case 'survive':
      if (t >= o.seconds) finish(w, true);
      break;
    case 'deliver': {
      const stop = o.stops[g.step];
      if (!stop) { finish(w, true); break; }
      if (dist(p.pos, stop) <= STOP_R) g.hold += DT; // the bar fills while he stands in the circle; it never empties
      if (g.hold >= o.holdSeconds) { advance(w); if (g.step >= o.stops.length) finish(w, true); }
      break;
    }
    case 'destroy':
    case 'boss':
      if (!w.enemies.some((e) => e.target && e.hp > 0)) finish(w, true);
      break;
    case 'rescue': {
      const i = Math.floor(g.step / 2);
      const c = o.casualties[i];
      if (!c) { finish(w, true); break; }
      if (g.step % 2 === 0) {
        if (dist(p.pos, c) <= STOP_R) g.hold += DT; // stay close for liftSeconds, then lift
        if (g.hold >= o.liftSeconds) { p.carrying = 1; advance(w); }
      } else if (dist(p.pos, o.base) <= 50) {
        p.carrying = 0;
        advance(w);
        if (g.step >= o.casualties.length * 2) finish(w, true);
      }
      break;
    }
    case 'hold': {
      const z = o.zone;
      const inside = p.pos.x >= z.x && p.pos.x <= z.x + z.w && p.pos.y >= z.y && p.pos.y <= z.y + z.h;
      g.outside = inside ? 0 : g.outside + DT;
      if (g.outside > o.graceSeconds || g.leaks >= o.maxLeaks) finish(w, false);
      else if (t >= o.seconds) finish(w, true);
      break;
    }
    case 'climb':
      if (p.pos.y <= o.summitY) finish(w, true);
      break;
    default: return assertNever(o);
  }
}

function crateSpot(w: World, angle: number): Vec {
  const { obstacles, size } = w.m;
  const spot = {
    x: clamp(w.p.pos.x + Math.cos(angle) * 190, 40, size.w - 40),
    y: clamp(w.p.pos.y + Math.sin(angle) * 190, 40, size.h - 40),
  };
  const blocker = (p: Vec) => obstacles.findIndex(o => SOLID[o.kind] && dist(p, o.pos) < o.r + PLAYER.r);
  const first = blocker(spot);
  if (first < 0) return spot;

  // Push radially first. Near walls or overlapping cover, try the rest of
  // each rim and keep the closest clear point to the original landing.
  const result = { ...spot }, candidate = { ...spot };
  let best = Infinity;
  for (let k = 0; k < obstacles.length; k++) {
    const o = obstacles[(first + k) % obstacles.length]!;
    if (!SOLID[o.kind]) continue;
    const r = o.r + PLAYER.r + 1e-6; // Keep roundoff outside the collision circle.
    const d = dist(o.pos, spot);
    if (d - r >= best) continue;
    const toward = angleTo(o.pos, spot);
    for (let i = 0; i < 16; i++) {
      const a = toward + i * Math.PI / 8;
      candidate.x = o.pos.x + Math.cos(a) * r;
      candidate.y = o.pos.y + Math.sin(a) * r;
      if (candidate.x < 40 || candidate.x > size.w - 40 || candidate.y < 40 || candidate.y > size.h - 40) continue;
      const shift = dist(spot, candidate);
      if (shift >= best || blocker(candidate) >= 0) continue;
      if (k === 0 && i === 0) return candidate;
      best = shift;
      result.x = candidate.x;
      result.y = candidate.y;
    }
  }
  return result;
}

/** Flares, shelling, falling rocks, power crates and radio lines: everything that runs on the clock. */
export function updateScript(w: World, t: number): void {
  const p = w.p;
  const mod = w.m.modifiers;
  const tm = w.timers;
  if (w.goal.flare > 0) w.goal.flare -= DT;
  if (mod.night) {
    tm.flare += DT;
    if (tm.flare >= mod.night.flareEvery) { tm.flare = 0; w.goal.flare = mod.night.flareFor; w.events.push({ type: 'flare' }); }
  }
  if (mod.shelling) {
    tm.shell += DT;
    if (tm.shell >= mod.shelling.every) {
      tm.shell = 0;
      for (let i = 0; i < mod.shelling.count; i++) {
        addBlast(w, 'them', { x: p.pos.x + rndRange(w.rng, -200, 200), y: p.pos.y + rndRange(w.rng, -200, 200) }, mod.shelling.radius, mod.shelling.damage, mod.shelling.fuse, 'shell');
      }
    }
  }
  if (mod.rockfall) {
    tm.rock += DT;
    if (tm.rock >= mod.rockfall.every) {
      tm.rock = 0;
      const x = clamp(p.pos.x + rndRange(w.rng, -300, 300), 40, w.m.size.w - 40);
      w.shots.push({ side: 'rock', pos: { x, y: p.pos.y - 760 }, vel: { x: 0, y: mod.rockfall.speed }, damage: mod.rockfall.damage, pierce: 0, life: 9, r: 24, hit: [] });
    }
  }
  const drop = w.m.drops[tm.drop];
  if (drop && t >= drop.t) {
    tm.drop++;
    const a = rnd(w.rng) * 2 * Math.PI;
    w.pickups.push({ kind: drop.kind, pos: crateSpot(w, a), value: 0 });
  }
  const line = w.m.radio[tm.radio];
  if (line && t >= line.t) { tm.radio++; w.events.push({ type: 'radio', key: line.key }); }
}

function collect(w: World, kind: PickupKind, value: number): void {
  const p = w.p;
  switch (kind) {
    case 'josh': addJosh(w, value); return; // too frequent for an event
    case 'dawai': p.hp = Math.min(p.maxHp, p.hp + POWERS.dawai.heal); break;
    case 'goli': p.goli = POWERS.goli.seconds; break;
    case 'gussa': p.gussa = POWERS.gussa.seconds; break;
    case 'roshni':
      p.reveal = POWERS.roshni.seconds;
      for (const e of w.enemies) e.slow = POWERS.roshni.slow;
      break;
    case 'tiranga': p.hp = p.maxHp; p.tiranga = POWERS.tiranga.seconds; break;
    case 'hawai': {
      // Air strike: a line of blasts through the soldier, pointed at the nearest enemy.
      let ang = -Math.PI / 2;
      let best = Infinity;
      for (const e of w.enemies) { const d = dist(e.pos, p.pos); if (d < best) { best = d; ang = angleTo(p.pos, e.pos); } }
      const h = POWERS.hawai;
      const half = (h.blasts - 1) / 2;
      for (let i = 0; i < h.blasts; i++) {
        const k = i - half;
        addBlast(w, 'us', { x: p.pos.x + Math.cos(ang) * k * h.spacing, y: p.pos.y + Math.sin(ang) * k * h.spacing }, h.radius, h.damage, h.fuse + Math.abs(k) * 0.06, 'hawai');
      }
      break;
    }
  }
  w.events.push({ type: 'pickup', kind });
}

export function updatePickups(w: World): void {
  const p = w.p;
  for (const k of w.pickups) {
    const d = dist(k.pos, p.pos);
    if (k.kind === 'josh' && d < PLAYER.magnet && d > 1) {
      const step = Math.min(d, 420 * DT);
      k.pos.x += ((p.pos.x - k.pos.x) / d) * step;
      k.pos.y += ((p.pos.y - k.pos.y) / d) * step;
    }
    if (dist(k.pos, p.pos) <= PLAYER.grab + (k.kind === 'josh' ? 0 : 8)) { collect(w, k.kind, k.value); k.value = -1; }
  }
  w.pickups = w.pickups.filter((k) => k.value >= 0);
}
