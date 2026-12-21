// Small 2D helpers. Math.sqrt only (exact on every engine), never Math.hypot.
import type { Rect, Vec } from './types.ts';

/** Creates a vector from two coordinates. `v(1, 2)` returns `{ x: 1, y: 2 }`. */
export const v = (x: number, y: number): Vec => ({ x, y });
/** Measures squared distance between two points. `dist2(v(0, 0), v(3, 4))` returns `25`. */
export const dist2 = (a: Vec, b: Vec): number => (a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y);
/** Measures straight-line distance between two points. `dist(v(0, 0), v(3, 4))` returns `5`. */
export const dist = (a: Vec, b: Vec): number => Math.sqrt(dist2(a, b));
/** Limits a value to an inclusive range, given lower then upper bounds. `clamp(12, 0, 10)` returns `10`. */
export const clamp = (x: number, lo: number, hi: number): number => (x < lo ? lo : x > hi ? hi : x);
/** Interpolates linearly from a to b as t goes from zero to one. `lerp(0, 10, 0.5)` returns `5`. */
export const lerp = (a: number, b: number, t: number): number => a + (b - a) * t;
/** Gives the direction from a to b in radians. `angleTo(v(0, 0), v(0, 1))` returns `Math.PI / 2`. */
export const angleTo = (a: Vec, b: Vec): number => Math.atan2(b.y - a.y, b.x - a.x);

/** Radians about the origin. Positive angles turn clockwise on the screen. */
export function rotate(a: Vec, angle: number): Vec {
  const cos = Math.cos(angle), sin = Math.sin(angle);
  return { x: a.x * cos - a.y * sin, y: a.x * sin + a.y * cos };
}

export function pointInRect(p: Vec, r: Rect): boolean {
  return p.x >= r.x && p.x <= r.x + r.w && p.y >= r.y && p.y <= r.y + r.h;
}

/** Returns a unit vector, or zero for near-zero length. `norm(3, 4)` returns `{ x: 0.6, y: 0.8 }`. */
export function norm(x: number, y: number): Vec {
  const l = Math.sqrt(x * x + y * y);
  return l < 1e-9 ? { x: 0, y: 0 } : { x: x / l, y: y / l };
}

/** Wraps the signed difference a - b into [-π, π]. `angleDiff(0.5, 0.2)` returns about `0.3`. */
export function angleDiff(a: number, b: number): number {
  let d = a - b;
  while (d > Math.PI) d -= 2 * Math.PI;
  while (d < -Math.PI) d += 2 * Math.PI;
  return d;
}

/** Distance from point p to the segment a-b. */
export function segDist(p: Vec, a: Vec, b: Vec): number {
  const dx = b.x - a.x, dy = b.y - a.y;
  const len2 = dx * dx + dy * dy;
  const t = len2 < 1e-9 ? 0 : clamp(((p.x - a.x) * dx + (p.y - a.y) * dy) / len2, 0, 1);
  return dist(p, { x: a.x + dx * t, y: a.y + dy * t });
}

export function must<T>(x: T | undefined, what: string): T {
  if (x === undefined) throw new Error(`missing ${what}`);
  return x;
}
