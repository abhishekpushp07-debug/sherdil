import type { Object3D } from 'three';
import type { ObstacleKind } from '../../core/types.ts';
import { makeRock, makeSandbags } from './object-cover.ts';
import { makeArtillery, makeBunker, makeDrone } from './object-machines.ts';
import { makePost, makeTruck } from './object-structures.ts';
import { makeIce, makeWire } from './object-surfaces.ts';

export function makeCover(kind: ObstacleKind, radius: number, seed: number): Object3D {
  switch (kind) {
    case 'rock': return makeRock(radius, seed);
    case 'sandbag': return makeSandbags(radius, seed);
    case 'post': return makePost(radius, seed);
    case 'truck': return makeTruck(radius, seed);
    case 'ice': return makeIce(radius, seed);
    case 'wire': return makeWire(radius, seed);
  }
}

export function makeMachine(kind: 'bunker' | 'top' | 'drone'): Object3D {
  switch (kind) {
    case 'bunker': return makeBunker();
    case 'top': return makeArtillery();
    case 'drone': return makeDrone();
  }
}
