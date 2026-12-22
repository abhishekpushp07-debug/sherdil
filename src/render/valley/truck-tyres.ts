import { BufferAttribute, BufferGeometry, Color } from 'three';
import type { Parts } from './object-geometry.ts';

// Axle offset, radius and colour of the band leading to this ring.
// The shoulder turns over a steel rim with a recessed dish and exposed cap.
const profile = [
  [.354,0,0],[.354,.221,0x1f2120],[.479,.221,0x2e302f],[.505,.192,0x3a3a38],
  [.514,.116,0x302f2d],[.526,.109,0x887e67],[.503,.079,0x766d58],
  [.535,.033,0x4c483c],[.535,0,0x797461],
] as const;

export function wheel(parts: Parts, side: number, z: number, r: number) {
  const pos: number[] = [], normal: number[] = [], colour: number[] = [];
  const tint = new Color();
  const segments = 14;
  for (let band = 1; band < profile.length; band++) {
    const [x0,d0] = profile[band-1]!;
    const [x1,d1,paint] = profile[band]!;
    const length = Math.hypot(x1-x0,d1-d0);
    const radial = (x1-x0)/length, axial = (d0-d1)/length;
    tint.setHex(paint);
    const vertex = (i: number, x: number, d: number) => {
      // Two tread edges sit on the ground, compressing the tyre under load.
      const angle = (i+.5)*2*Math.PI/segments;
      const c = Math.cos(angle), s = Math.sin(angle)*side;
      const y = Math.max(0,.215-d*c);
      pos.push(side*x*r,y*r,(z+d*s)*r);
      normal.push(axial*side,-radial*c,radial*s);
      const light = (y < .018 ? .36 : y > .35 ? .62 : 1) * (d === .079 ? .48 : 1);
      colour.push(tint.r*light,tint.g*light,tint.b*light);
    };
    for (let i = 0; i < segments; i++) {
      if (d0) {
        vertex(i,x0,d0); vertex(i,x1,d1); vertex(i+1,x0,d0);
      }
      if (d1) {
        vertex(i+1,x0,d0); vertex(i,x1,d1); vertex(i+1,x1,d1);
      }
    }
  }
  const geometry = new BufferGeometry();
  geometry.setAttribute('position',new BufferAttribute(new Float32Array(pos),3));
  geometry.setAttribute('normal',new BufferAttribute(new Float32Array(normal),3));
  geometry.setAttribute('color',new BufferAttribute(new Float32Array(colour),3));
  parts.push(geometry);
}
