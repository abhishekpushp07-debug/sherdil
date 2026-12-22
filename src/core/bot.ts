// A simple test player. It reads the world, returns a move, and picks cards by a fixed taste.
// It proves a mission can be won, and it produces the numbers printed in the books.
import { ENEMIES } from './data/enemies.ts';
import { angleDiff, angleTo, dist, norm, segDist } from './geom.ts';
import type { Choice, Enemy, Input, Vec, World } from './types.ts';

function goalPoint(w: World): { at: Vec; pull: number } | null {
  const p = w.p.pos;
  const o = w.m.objective;
  switch (o.kind) {
    case 'survive': return null;
    case 'deliver': { const s = o.stops[w.goal.step]; return s ? { at: s, pull: 3 } : null; }
    case 'rescue': {
      const c = o.casualties[Math.floor(w.goal.step / 2)];
      return w.goal.step % 2 === 1 ? { at: o.base, pull: 3 } : c ? { at: c, pull: 3 } : null;
    }
    case 'hold': return { at: { x: o.zone.x + o.zone.w / 2, y: o.zone.y + o.zone.h * 0.45 }, pull: 0 };
    case 'climb': return { at: { x: p.x, y: o.summitY - 40 }, pull: 3 };
    case 'destroy':
    case 'boss': {
      let best: Enemy | null = null;
      const bunkersFirst = o.kind === 'boss' && w.enemies.some((e) => e.kind === 'bunker' && e.hp > 0);
      for (const e of w.enemies) if ((bunkersFirst ? e.kind === 'bunker' : e.target) && e.hp > 0 && (!best || dist(e.pos, p) < dist(best.pos, p))) best = e;
      if (!best) return null;
      if (best.kind === 'bunker') return { at: { x: best.pos.x - Math.cos(best.face) * 130, y: best.pos.y - Math.sin(best.face) * 130 }, pull: 2.5 };
      const d = dist(best.pos, p);
      const want = best.kind === 'boss' ? 340 : 200;
      if (d > want + 50) return { at: best.pos, pull: 2 };
      if (d < want - 60) return { at: { x: p.x * 2 - best.pos.x, y: p.y * 2 - best.pos.y }, pull: 2 };
      return null;
    }
  }
}

export function botMove(w: World): Vec {
  const p = w.p.pos;
  let fx = 0, fy = 0;
  const push = (from: Vec, k: number): void => { const d = norm(p.x - from.x, p.y - from.y); fx += d.x * k; fy += d.y * k; };

  let danger = 0;
  let inArc = false;
  let escape = false; // standing in a shell circle: getting out comes before everything else
  for (const e of w.enemies) {
    const def = ENEMIES[e.kind];
    const d = dist(e.pos, p);
    const a = def.attack;
    if (a.kind === 'contact' || a.kind === 'boss') {
      const R = e.kind === 'boss' ? 300 : 210;
      if (d < R) { const k = (1 - d / R) ** 2 * (e.kind === 'bhaari' ? 9 : e.kind === 'boss' ? 14 : 6); push(e.pos, k); danger += k; }
    } else if (a.kind === 'dive') {
      if (d < 170) { const k = (1 - d / 170) ** 2 * 7; push(e.pos, k); danger += k; }
    } else if (a.kind === 'mg' && d < a.range + 40) {
      const off = angleDiff(angleTo(e.pos, p), e.face);
      if (Math.abs(off) < a.arc + 0.15) { // inside the firing arc: circle round the bunker until out of it
        const side = off >= 0 ? 1 : -1;
        const ang = angleTo(e.pos, p) + (side * Math.PI) / 2;
        fx += Math.cos(ang) * 8; fy += Math.sin(ang) * 8;
        inArc = true;
      }
    } else if (a.kind === 'snipe' && e.aimAt) {
      const dir = norm(e.aimAt.x - e.pos.x, e.aimAt.y - e.pos.y);
      const b = { x: e.pos.x + dir.x * a.range, y: e.pos.y + dir.y * a.range };
      if (segDist(p, e.pos, b) < 46) { const cross = dir.x * (p.y - e.pos.y) - dir.y * (p.x - e.pos.x) >= 0 ? 1 : -1; fx += -dir.y * cross * 7; fy += dir.x * cross * 7; }
    }
  }
  for (const b of w.blasts) {
    if (b.side !== 'them') continue;
    const d = dist(b.pos, p);
    if (d < b.r + 45) { push(b.pos, 10 * (1 - d / (b.r + 45)) + 2); if (d < b.r + 20) escape = true; }
  }
  for (const s of w.shots) {
    if (s.side === 'them') { // step out of the path of a bullet that is about to arrive
      const rx = p.x - s.pos.x, ry = p.y - s.pos.y;
      const sp = Math.sqrt(s.vel.x * s.vel.x + s.vel.y * s.vel.y);
      const along = (rx * s.vel.x + ry * s.vel.y) / sp;
      const cross = (s.vel.x * ry - s.vel.y * rx) / sp;
      if (along > 0 && along < 170 && Math.abs(cross) < 34) { const sgn = cross >= 0 ? 1 : -1; fx += (-s.vel.y / sp) * sgn * 6; fy += (s.vel.x / sp) * sgn * 6; }
      continue;
    }
    if (s.side === 'rock' && s.pos.y < p.y && p.y - s.pos.y < 380 && Math.abs(s.pos.x - p.x) < 60) fx += (p.x >= s.pos.x ? 1 : -1) * 12;
  }

  let g = goalPoint(w);
  const o = w.m.objective;
  // Build up first: no pushing for the goal until level 7 (bridge and survive missions have no travel).
  if (g && o.kind !== 'hold' && w.p.level < 6 && w.tick < 60 * 30 && w.p.carrying === 0) g = null;
  if ((inArc || escape) && o.kind !== 'hold') g = null;
  // Standing on a stop or kneeling by a casualty: hold your ground unless badly hurt.
  if (g && dist(g.at, p) < 70 && (o.kind === 'deliver' || o.kind === 'rescue') && w.p.hp > w.p.maxHp * 0.35) { fx *= 0.15; fy *= 0.15; }
  if (o.kind === 'hold' && g) {
    const z = o.zone; // never drift out of the zone
    const d = norm(g.at.x - p.x, g.at.y - p.y);
    const k = dist(g.at, p) / 60;
    fx += d.x * k; fy += d.y * k;
    if (p.y > z.y + z.h - 70) fy -= 12;
    if (p.y < z.y + 70) fy += 12;
  } else if (g) {
    const d = norm(g.at.x - p.x, g.at.y - p.y);
    fx += d.x * g.pull; fy += d.y * g.pull;
  } else {
    // No goal right now: circle the middle of the map (survive) or the start point (building up).
    const c = o.kind === 'survive' ? { x: w.m.size.w / 2, y: w.m.size.h / 2 } : { x: w.m.size.w / 2, y: w.m.start.y - 260 };
    const d = norm(c.x - p.x, c.y - p.y);
    const far = dist(c, p);
    const leash = o.kind === 'survive' ? 380 : 240;
    fx += -d.y * 1.2 + d.x * (far > leash ? 2.5 : 0); fy += d.x * 1.2 + d.y * (far > leash ? 2.5 : 0);
  }

  for (const k of w.pickups) {
    const d = dist(k.pos, p);
    const want = k.kind === 'josh' ? (d < 240 && danger < 3 ? 1.6 : 0)
      : k.kind === 'dawai' ? (w.p.hp < w.p.maxHp * 0.6 && d < 1200 ? 5 : 0)
      : d < 450 ? 3 : 0;
    if (want > 0 && d > 1) { fx += ((k.pos.x - p.x) / d) * want; fy += ((k.pos.y - p.y) / d) * want; }
  }

  const { w: W, h: H } = w.m.size;
  const wall = (gap: number): number => (gap < 150 ? 12 * (1 - gap / 150) ** 2 + 1 : 0); // corners are death traps
  fx += wall(p.x) - wall(W - p.x);
  fy += wall(p.y) - wall(H - p.y);
  return norm(fx, fy);
}

export type Taste = 'saathi' | 'weapons';

function taste(c: Choice, style: Taste): number {
  switch (c.kind) {
    case 'saathi': return c.add ? 100 : 74;
    case 'weapon': {
      const fresh = { insas: 0, bayonet: 92, lmg: 88, grenade: 84, mortar: 82, bofors: 70, sniper: 60 }[c.id];
      // Only a new weapon changes priority. The order within that group stays fixed.
      if (c.toLevel === 1) return style === 'weapons' ? 101 + fresh : fresh;
      return 76 + (c.id === 'insas' ? 3 : 0) - c.toLevel * 0.1;
    }
    case 'passive': return { jacket: 75, dawai: 73, helmet: 66 }[c.id];
    case 'heal': return 5;
  }
}

export function botPick(w: World, style: Taste = 'saathi'): number {
  let best = 0, bestScore = -1;
  w.choices.forEach((c, i) => { const s = taste(c, style); if (s > bestScore) { bestScore = s; best = i; } });
  return best;
}

export function botWith(style: Taste): (w: World) => Input {
  return (w) => {
    if (w.status === 'choosing') return { mx: 0, my: 0, pick: botPick(w, style) };
    const m = botMove(w);
    return { mx: m.x, my: m.y, pick: -1 };
  };
}

export const botInput = botWith('saathi');
