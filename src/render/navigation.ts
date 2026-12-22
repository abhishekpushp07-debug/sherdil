import { VIEW } from '../core/data/arsenal.ts';
import { vision } from '../core/combat.ts';
import type { Rect, Vec, World } from '../core/types.ts';

export type Cue = Vec & { angle: number };
const radius = 38;

export function camera(w: World): Vec {
  const { w: W, h: H } = w.m.size;
  const cx = W <= VIEW.w ? (W - VIEW.w) / 2 : Math.min(Math.max(w.p.pos.x - VIEW.w / 2, 0), W - VIEW.w);
  const cy = H <= VIEW.h ? (H - VIEW.h) / 2 : Math.min(Math.max(w.p.pos.y - VIEW.h * 0.55, 0), H - VIEW.h);
  return { x: cx, y: cy };
}

/** World-space bearing, clipped to the safe screen rectangle for the entire cue. */
export function edgeCue(player: Vec, goal: Vec, cam: Vec, safe: Rect, inset = radius): Cue | null {
  const gx = goal.x - cam.x, gy = goal.y - cam.y;
  if (gx >= 0 && gx <= VIEW.w && gy >= 0 && gy <= VIEW.h) return null;
  const dx = goal.x - player.x, dy = goal.y - player.y;
  if (dx === 0 && dy === 0) return null;
  const left = safe.x + inset, right = safe.x + safe.w - inset;
  const top = safe.y + inset, bottom = safe.y + safe.h - inset;
  if (right < left || bottom < top) return null;

  const px = player.x - cam.x, py = player.y - cam.y;
  const side = dx > 0 ? right : left, cap = dy > 0 ? bottom : top;
  const tx = dx === 0 ? Infinity : (side - px) / dx;
  const ty = dy === 0 ? Infinity : (cap - py) / dy;
  // The player can be under a HUD strip, where a ray may miss the safe area.
  const t = Math.max(0, Math.min(tx, ty));
  const x = tx <= ty ? side : Math.max(left, Math.min(right, px + t * dx));
  const y = ty <= tx ? cap : Math.max(top, Math.min(bottom, py + t * dy));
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

const field = { x: 0, y: 164, w: VIEW.w, h: 1172 - 164 };
const RADIO_TOP = 1024;
const right = field.w - radius;
const powerLeft = 490 - radius - 6, powerBottom = 404 + radius + 6;
const clearance = 120;

// Slide along an edge, keeping enough space for the player and aim area.
function slide(value: number, player: number, low: number, high: number): number {
  const before = player - clearance, after = player + clearance;
  return after > high || (value < player && before >= low) ? before : after;
}

export function radioTopFor(playerScreenY: number, hasRadio: boolean): number | null {
  if (!hasRadio) return null;
  return playerScreenY >= 980 ? 800 : RADIO_TOP;
}

export function fieldCue(w: World, cam: Vec, goal: Vec, radio: number | boolean | null): Cue | null {
  return screenCue(w, cam, w.p.pos, goal, radio);
}

export function screenCue(w: World, cam: Vec, origin: Vec, goal: Vec, radio: number | boolean | null,
  maxY = Infinity, leftPause = false): Cue | null {
  if (leftPause) {
    const axis = 2 * cam.x + VIEW.w;
    const cue = screenCue(w, cam, { x: axis - origin.x, y: origin.y }, { x: axis - goal.x, y: goal.y }, radio, maxY);
    return cue && { ...cue, x: VIEW.w - cue.x, angle: Math.atan2(Math.sin(cue.angle), -Math.cos(cue.angle)) };
  }
  if (w.status !== 'playing') return null;
  const radioTop = radio === true ? RADIO_TOP : typeof radio === 'number' ? radio : null;
  const bottom = Math.min(radioTop ?? field.y + field.h, maxY + radius);
  const startY = w.m.objective.kind === 'boss' ? 220 : field.y;
  const top = startY + radius;
  const safe = { ...field, y: startY, h: bottom - startY };
  const p = w.p;
  const cue = edgeCue(origin, goal, cam, safe);
  if (!cue) return null;
  const px = origin.x - cam.x, py = origin.y - cam.y;
  const active = p.gussa > 0 || p.goli > 0 || p.reveal > 0 || p.tiranga > 0;
  let { x, y } = cue;
  if (active && x > powerLeft && y < powerBottom) {
    // Stop where the bearing enters the power panel. If already inside, use the nearer side.
    const tx = px < powerLeft ? (powerLeft - px) / (x - px) : 0;
    const ty = py > powerBottom ? (powerBottom - py) / (y - py) : 0;
    if (tx > ty) {
      y = Math.max(top, py + tx * (y - py));
      x = powerLeft;
    } else if (ty > 0) {
      x = Math.min(right, px + ty * (x - px));
      y = powerBottom;
    } else if (x - powerLeft < powerBottom - y) x = powerLeft;
    else y = powerBottom;
  }
  const dx = x - px, dy = y - py;
  if (dx * dx + dy * dy < clearance * clearance) {
    if (x === radius || x === right || (active && x === powerLeft)) {
      y = slide(y, py, active && x > powerLeft ? powerBottom : top, safe.y + safe.h - radius);
    } else {
      x = slide(x, px, radius, active && y < powerBottom ? powerLeft : right);
    }
  }
  if (x !== cue.x || y !== cue.y) {
    cue.x = x;
    cue.y = y;
    cue.angle = Math.atan2(goal.y - cam.y - y, goal.x - cam.x - x);
  }
  return cue;
}
