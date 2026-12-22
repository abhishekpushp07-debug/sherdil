import { dist } from '../core/geom.ts';
import { coverAlong, penetrates } from './cover.ts';
import { COVER_HEIGHT, COVER_PENETRATION_SCALE, TARGET_COVER_DISTANCE, TARGET_COVER_RISE } from './data/index.ts';
import { shapeContains } from './scenario.ts';
import type { Cover, Shape, Vec2, World2 } from './types.ts';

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

export function groundAt(world: World2, pos: Vec2): number {
  for (const zone of world.zones) if (shapeContains(zone.shape, pos)) return zone.ground;
  return 0;
}

function contactGround(world: World2, a: Vec2, b: Vec2, t: number): number {
  if (!world.zones.length) return 0;
  return groundAt(world, { x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t });
}

type Contact = { t: number; piece: Cover };

// Sight can stop immediately. Shots need all intersections in order of travel.
function obstructed(
  world: World2, from: Vec2, eyeHeight: number, to: Vec2, targetHeight: number,
  pieces: readonly Cover[], hits?: Contact[],
): boolean {
  const viewerGround = groundAt(world, from), targetGround = groundAt(world, to);
  const eye = viewerGround + eyeHeight, target = targetGround + targetHeight;
  for (const piece of pieces) {
    const { shape } = piece;
    const h = COVER_HEIGHT[piece.height];
    if (!world.zones.length && Math.min(eye, target) > h) continue;
    const near = crossing(from, to, shape);
    if (near === null || near === 0) continue; // The viewer can look out of their own cover.
    if (eye + (target - eye) * near > h + contactGround(world, from, to, near)) {
      // The opposite face can sit on higher ground or meet a descending ray.
      const far = crossing(to, from, shape);
      if (far === null) continue;
      const top = h + contactGround(world, to, from, far);
      const sheltered = target <= top && viewerGround - targetGround < TARGET_COVER_RISE
        && far * dist(from, to) <= TARGET_COVER_DISTANCE;
      if (!sheltered && target + (eye - target) * far > top) continue;
    }
    if (!hits) return true;
    hits.push({ t: near, piece });
  }
  return Boolean(hits?.length);
}

export function lineOfSight(world: World2, from: Vec2, eyeHeight: number, to: Vec2, targetHeight: number): boolean {
  return !obstructed(world, from, eyeHeight, to, targetHeight, coverAlong(world.cover, from, to));
}

export function lineOfSightBrute(world: World2, from: Vec2, eyeHeight: number, to: Vec2, targetHeight: number): boolean {
  return !obstructed(world, from, eyeHeight, to, targetHeight, world.cover);
}

/** Crossed IDs include the first blocking piece, if any, and nothing beyond it. */
export function bulletPath(world: World2, from: Vec2, fromHeight: number, to: Vec2, toHeight: number, pen: number) {
  const hits: Contact[] = [];
  obstructed(world, from, fromHeight, to, toHeight, coverAlong(world.cover, from, to), hits);
  hits.sort((a, b) => a.t - b.t || a.piece.id - b.piece.id);
  const crossed: number[] = [];
  let scale = 1;
  for (const { piece } of hits) {
    crossed.push(piece.id);
    if (!penetrates(piece.material, pen)) return { blocked: true, scale: 0, crossed };
    scale *= COVER_PENETRATION_SCALE;
  }
  return { blocked: false, scale, crossed };
}
