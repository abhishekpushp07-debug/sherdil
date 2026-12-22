import type { Shape, Vec2 } from './types.ts';

/** First contact along the closed segment, including tangency and starting inside. */
export function crossing(from: Vec2, to: Vec2, shape: Shape): number | null {
  const dx = to.x - from.x, dy = to.y - from.y;
  const x = shape.x - from.x, y = shape.y - from.y;
  if (shape.kind === 'circle') {
    const r2 = shape.r * shape.r;
    const outside = x * x + y * y - r2;
    if (outside <= 0) return 0;
    const along = x * dx + y * dy;
    if (along <= 0) return null; // Moving away or stationary.
    // The cross product avoids subtracting two long squared distances at a graze.
    const cross = x * dy - y * dx;
    const disc = r2 * (dx * dx + dy * dy) - cross * cross;
    if (disc < 0) return null;
    const first = outside / (along + Math.sqrt(disc));
    return first <= 1 ? first : null;
  }

  // Intersect the segment's parameter interval with each axis-aligned slab.
  const right = shape.x + shape.w - from.x, bottom = shape.y + shape.h - from.y;
  let enter = 0, exit = 1;
  if (dx === 0) {
    if (x > 0 || right < 0) return null;
  } else {
    const a = x / dx, b = right / dx;
    enter = Math.max(enter, Math.min(a, b));
    exit = Math.min(exit, Math.max(a, b));
  }
  if (dy === 0) {
    if (y > 0 || bottom < 0) return null;
  } else {
    const a = y / dy, b = bottom / dy;
    enter = Math.max(enter, Math.min(a, b));
    exit = Math.min(exit, Math.max(a, b));
  }
  return enter <= exit ? enter : null;
}
