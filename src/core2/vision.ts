import { angleDiff, angleTo, dist2 } from '../core/geom.ts';
import { eyeOf, FOE_EYES, HEIGHT_EDGE, LAMP_SIGHT_RADIUS, SOLDIER_EYES, STANCE2, WEATHER2 } from './data/index.ts';
import { groundAt, lineOfSight } from './los.ts';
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

export function visionRange(world: World2, viewer: Soldier | Foe, target?: Vec2): number {
  const { weather, lights } = world;
  const lit = target !== undefined && (weather === 'dusk' || weather === 'night')
    && lights.some(({ pos }) => (pos.x - target.x) ** 2 + (pos.y - target.y) ** 2 <= LAMP_SIGHT_RADIUS ** 2);
  return eyesOf(viewer).sight * WEATHER2[lit ? 'clear' : weather];
}

export function canSee(world: World2, viewer: Soldier | Foe, target: Soldier | Foe): boolean {
  const range = visionRange(world, viewer, target.pos) * STANCE2[target.stance].sight;
  const distance2 = dist2(viewer.pos, target.pos);
  if (distance2 > range * range) return false;
  const halfCone = eyesOf(viewer).cone * Math.PI / 360;
  if (distance2 > 0 && halfCone < Math.PI
      && Math.abs(angleDiff(angleTo(viewer.pos, target.pos), viewer.facing)) > halfCone) return false;
  return lineOfSight(world, viewer.pos, eyeOf(viewer), target.pos, eyeOf(target));
}

export function updateVisible(world: World2): void {
  const { visible, soldier, foes } = world;
  visible.length = 0;
  for (const foe of foes) {
    if (canSee(world, soldier, foe)) visible.push(foe.id);
  }
  visible.sort((a, b) => a - b);
}
