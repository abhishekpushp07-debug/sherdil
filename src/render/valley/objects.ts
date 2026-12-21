import type { Object3D } from 'three';
import type { ObstacleKind } from '../../core/types.ts';
import { makeRock, makeSandbags } from './object-cover.ts';

export function makeCover(kind: Extract<ObstacleKind, 'rock' | 'sandbag'>, radius: number, seed: number): Object3D {
  return kind === 'rock' ? makeRock(radius, seed) : makeSandbags(radius, seed);
}
