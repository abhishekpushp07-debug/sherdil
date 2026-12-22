import { HEIGHT_EDGE } from './data/index.ts';
import { groundAt } from './los.ts';
import type { Vec2, World2 } from './types.ts';

/** Terrain modifier for accuracy and both ranges in phase 5. */
export function heightFactor(world: World2, from: Vec2, to: Vec2): number {
  const rise = groundAt(world, from) - groundAt(world, to);
  return rise >= HEIGHT_EDGE.metres ? HEIGHT_EDGE.factor : 1;
}
