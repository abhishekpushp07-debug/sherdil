import { Group } from 'three';
import { floor, scatter } from './land-floor.ts';
import { ridges } from './land-relief.ts';

/** Static scenery in metres. The mission occupies 0..width on X and 0..depth on Z. */
export function makeLandscape(width: number, depth: number): Group {
  const land = new Group();
  land.name = 'Valley';
  land.add(ridges(width, depth), floor(width, depth), scatter(width, depth));
  return land;
}
