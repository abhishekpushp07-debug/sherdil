import { FOE_EYES, HEIGHT_EDGE, SOLDIER_EYES, WEATHER2 } from './data/index.ts';
import { groundAt } from './los.ts';
import type { Foe, Soldier, Vec2, World2 } from './types.ts';

/** Terrain modifier for accuracy and both ranges in phase 5. */
export function heightFactor(world: World2, from: Vec2, to: Vec2): number {
  const rise = groundAt(world, from) - groundAt(world, to);
  return rise >= HEIGHT_EDGE.metres ? HEIGHT_EDGE.factor : 1;
}

function hasFoeEyes(kind: string): kind is keyof typeof FOE_EYES {
  return Object.hasOwn(FOE_EYES, kind);
}

function eyesOf(viewer: Soldier | Foe) {
  if (!('kind' in viewer)) return SOLDIER_EYES;
  if (!hasFoeEyes(viewer.kind)) throw new Error(`Unknown foe kind ${viewer.kind}`);
  return FOE_EYES[viewer.kind];
}

export function visionRange(world: World2, viewer: Soldier | Foe): number {
  return eyesOf(viewer).sight * WEATHER2[world.weather];
}
