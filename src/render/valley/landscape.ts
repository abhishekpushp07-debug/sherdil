import { Group } from 'three';
import { canopy } from './breeze.ts';
import { floor, scatter } from './land-floor.ts';
import { pines } from './land-pines.ts';
import { ridges } from './land-relief.ts';

/** Static scenery in metres. The mission occupies 0..width on X and 0..depth on Z. */
export function makeLandscape(width: number, depth: number) {
  const land = new Group();
  land.name = 'Valley';
  const ground = [ridges(width, depth), floor(width, depth)];
  const trees = pines(width, depth, ground);
  land.add(...ground, scatter(width, depth), trees);
  return Object.assign(land, { breeze: canopy(trees.material) });
}
