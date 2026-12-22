import { Group, type Object3D } from 'three';
import type { World } from '../../core/types.ts';
import type { Fx } from '../draw.ts';
import { makeCombatEffects } from './effect-combat.ts';
import { makeObjectives } from './effect-objectives.ts';
import { effectSight } from './effect-pool.ts';
import { snowfall } from './spindrift.ts';

export function makeEffects(flash?: Object3D, reducedMotion = false): { root: Group; update(w: World, fx: Fx): void } {
  const root = new Group();
  root.name = 'mission-effects';
  const objectives = makeObjectives(root);
  const combat = makeCombatEffects(root, flash);
  const snow = snowfall(root, reducedMotion);
  return { root, update(world, fx) {
    const sight = effectSight(world);
    objectives(world, sight);
    combat(world, fx, sight);
    snow(world);
  } };
}
