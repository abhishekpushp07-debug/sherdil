import type { Object3D } from 'three';
import type { ObstacleKind } from '../../core/types.ts';
import { makeRock, makeSandbags } from './object-cover.ts';
import { makePost, makeTruck } from './object-structures.ts';

export function makeCover(kind: Extract<ObstacleKind, 'rock' | 'sandbag' | 'post' | 'truck'>, radius: number, seed: number): Object3D {
  switch (kind) {
    case 'rock': return makeRock(radius, seed);
    case 'sandbag': return makeSandbags(radius, seed);
    case 'post': return makePost(radius, seed);
    case 'truck': return makeTruck(radius, seed);
  }
}
