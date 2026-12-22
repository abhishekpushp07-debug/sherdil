import { Group } from 'three';
import type { Obstacle } from '../../core/types.ts';
import { canopy } from './breeze.ts';
import { bakeCoverContact } from './land-contact.ts';
import { floor, scatter } from './land-floor.ts';
import { pines } from './land-pines.ts';
import { ridges } from './land-relief.ts';

/** Static scenery in metres. The mission occupies 0..width on X and 0..depth on Z. */
export function makeLandscape(width: number, depth: number, obstacles: readonly Obstacle[] = []) {
  const land = new Group();
  land.name = 'Valley';
  const snow = floor(width, depth);
  bakeCoverContact(snow, obstacles);
  const ground = [ridges(width, depth), snow];
  const trees = pines(width, depth, ground);
  land.add(...ground, scatter(width, depth), trees);
  return Object.assign(land, { breeze: canopy(trees.material) });
}
