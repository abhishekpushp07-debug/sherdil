import { BufferAttribute, type DataTexture } from 'three';
import { grain, tile } from './land-grain.ts';
import { object, type Parts } from './object-geometry.ts';

// One linear texture, with runoff streaks and small blisters in faded paint.
let shared: DataTexture | undefined;

// Radial grooves, fasteners and vent holes stay concentric at every scale.
function rim(x: number, y: number): number {
  const radius = Math.hypot(x,y), angle = Math.atan2(y,x);
  const grit = .16*tile(x,y,128);
  if (radius > .185) return (.53 + grit)*(Math.sin(28*angle + radius*80) > .34 ? .38 : 1);
  if (radius > .119) return .6 + .15*Math.cos(radius*269) + grit;
  if (radius > .097) return .89 + grit;
  if (radius > .072) return Math.cos(8*angle) < -.12 ? .09 : .42 + grit;
  if (radius > .047) return Math.cos(8*angle) > .5 ? 1 : .34 + grit;
  return .71 + grit;
}

function reflection(x: number, y: number): number {
  const ridge = .32 + .14*Math.sin(x*7) + .21*tile(x,0,8) + .12*tile(x,0,16);
  const distance = y - ridge;
  const forest = .33 + .19*tile(x,.5,16) - .24*Math.abs(17*x-Math.round(17*x));
  const rock = distance < -.09 ? .25 : .55 + .28*tile(x,y,32);
  const reflected = y < forest ? .15 : distance < 0 ? rock : .97 - .36*(y-ridge);
  const frost = Math.max(0,.21 - Math.min(y,1-y,x,1-x));
  return reflected + frost*tile(x,y,64)*2;
}

function atlas() {
  if (shared) return shared;
  const map = grain(128,(u,v) => {
    if (u >= .5 && v < .5) return rim(u-.75,v-.25);
    if (u >= .5 && u < .75 && v < .75) {
      // Two courses of alternating chevrons per tyre segment.
      const lane = Math.abs(u-.625);
      const lug = Math.cos(20*Math.PI*(v - .62*lane));
      return lane < .008 || lug < -.36 ? .16 : .62 + .36*tile(u,v,128);
    }
    if (u >= .5 && v >= .75) return reflection((u-.53)/.44,(v-.784)/.182);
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
