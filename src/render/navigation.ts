import { VIEW } from '../core/data/arsenal.ts';
import { vision } from '../core/combat.ts';
import type { Rect, Vec, World } from '../core/types.ts';

export type Cue = Vec & { angle: number };
const radius = 38;

/** World-space bearing, clipped to the safe screen rectangle for the entire cue. */
export function edgeCue(player: Vec, goal: Vec, cam: Vec, safe: Rect): Cue | null {
  const gx = goal.x - cam.x, gy = goal.y - cam.y;
  if (gx >= 0 && gx <= VIEW.w && gy >= 0 && gy <= VIEW.h) return null;
  const dx = goal.x - player.x, dy = goal.y - player.y;
  if (dx === 0 && dy === 0) return null;
  const left = safe.x + radius, right = safe.x + safe.w - radius;
  const top = safe.y + radius, bottom = safe.y + safe.h - radius;
  if (right < left || bottom < top) return null;

  const px = player.x - cam.x, py = player.y - cam.y;
  const tx = dx === 0 ? Infinity : ((dx > 0 ? right : left) - px) / dx;
  const ty = dy === 0 ? Infinity : ((dy > 0 ? bottom : top) - py) / dy;
  // The player can be under a HUD strip, where a ray may miss the safe area.
  const t = Math.max(0, Math.min(tx, ty));
  const x = Math.max(left, Math.min(right, px + t * dx));
  const y = Math.max(top, Math.min(bottom, py + t * dy));
  return { x, y, angle: Math.atan2(gy - y, gx - x) };
}

export function knownTarget(w: World): Vec | null {
  const { kind } = w.m.objective;
  if (w.status !== 'playing' || (kind !== 'destroy' && kind !== 'boss')) return null;
  const sight = vision(w);
  let nearest: Vec | null = null, best = sight * sight;
  for (const e of w.enemies) {
    if (!e.target || !e.fixed || e.hp <= 0) continue;
    if (kind === 'boss' ? e.kind !== 'boss' : e.kind !== 'bunker' && e.kind !== 'top') continue;
    // createWorld spawns placements first, starting at ID 1. A boss can move even if fixed.
    const placed = w.m.placed[e.id - 1];
    if (!placed?.target || placed.kind !== e.kind || placed.pos.x !== e.pos.x || placed.pos.y !== e.pos.y) continue;
    const dx = placed.pos.x - w.p.pos.x, dy = placed.pos.y - w.p.pos.y;
    const distance = dx * dx + dy * dy;
    if (distance > best) continue;
    best = distance;
    nearest = placed.pos;
  }
  return nearest;
}
