import { BufferAttribute, type DataTexture } from 'three';
import { grain, tile } from './land-grain.ts';
import { object, type Parts } from './object-geometry.ts';

// One linear texture, with runoff streaks and small blisters in faded paint.
let shared: DataTexture | undefined;

function atlas() {
  if (shared) return shared;
  const map = grain(128,(u,v) => {
    if (u >= .5) return .92;
    const speck = tile(u,v,128);
    const bloom = tile(u,v,16) + .28*tile(u,v,64);
    const drip = tile(u,v*.12,64);
    const chip = Math.max(0,Math.min(1,(bloom+.36*speck-1.08)*9));
    return .49 + .32*speck + .28*drip + .14*bloom - .31*chip;
  });
  shared = map;
  map.addEventListener('dispose',() => { if (shared === map) shared = undefined; });
  return map;
}

export function finishTruck(parts: Parts, radius: number) {
  for (const piece of parts) {
    if (!piece.hasAttribute('uv')) {
      const pos = piece.getAttribute('position'), normal = piece.getAttribute('normal');
      const uv = new Float32Array(pos.count*2);
      for (let i = 0; i < pos.count; i++) {
        const x = pos.getX(i)/radius, y = pos.getY(i)/radius, z = pos.getZ(i)/radius;
        const roof = Math.abs(normal.getY(i)) > .7;
        const side = Math.abs(normal.getX(i)) > .7;
        uv[2*i] = .25 + (side ? z : x)*.23;
        uv[2*i+1] = roof ? .5+z*.46 : .03+y;
      }
      piece.setAttribute('uv',new BufferAttribute(uv,2));
    }
    piece.scale(.96,1,.96);
  }
  const truck = object(parts,'Weathered disabled cargo truck',.84,.1);
  truck.material.map = truck.material.bumpMap = atlas();
  truck.material.bumpScale = .018;
  return truck;
}
