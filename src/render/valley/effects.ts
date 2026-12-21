import { Group } from 'three';
import type { World } from '../../core/types.ts';
import type { Fx } from '../draw.ts';
import { makeObjectives } from './effect-objectives.ts';
import { effectSight } from './effect-pool.ts';

export function makeEffects(): { root: Group; update(w: World, fx: Fx): void } {
  const root = new Group();
  root.name = 'mission-effects';
  const objectives = makeObjectives(root);
  return { root, update: (world) => objectives(world, effectSight(world)) };
}
