import { CylinderGeometry, PlaneGeometry } from 'three';
import type { Vec } from '../../core/types.ts';
import { METRE } from './camera.ts';
import { block, grain, link, object, part, type Parts } from './object-geometry.ts';

/** A low field litter set to one side of the clear approach. */
export function rescueStation(base: Vec) {
  const parts: Parts = [];
  for (const side of [-1, 1]) {
    const x = side * .29;
    link(parts, [x, .124, -1.03], [x, .124, 1.03], .022, '#767d73');
    for (const end of [-1, 1]) {
      link(parts, [x, .124, end * .85], [x, .124, end * 1.08], .032, '#434640');
      link(parts, [x, .118, end * .59], [side * .32, .006, end * .65], .017, '#5b655d');
    }
  }
  for (const z of [-.59, .59]) block(parts, [.60, .019, .043], [0, .066, z], '#525c53');
  const sling = new PlaneGeometry(.56, 1.68, 4, 5).rotateX(-Math.PI / 2);
  const points = sling.getAttribute('position');
  for (let i = 0; i < points.count; i++) {
    const x = points.getX(i), z = points.getZ(i);
    points.setY(i, .121 - .035 * (1 - (x / .28) ** 2) + .004 * Math.sin(14 * z + 6 * x));
  }
  sling.computeVertexNormals();
  part(parts, sling, (color, x, y, z) => {
    const edge = Math.abs(x) > .25 || Math.abs(z) > .81;
    color.setHex(edge ? 0x56594d : 0x72765f).multiplyScalar(.82 + .26 * grain(x, y, z, 20));
  });

  const blanket = new CylinderGeometry(.058, .058, .46, 7).rotateZ(Math.PI / 2)
    .scale(1, .76, 1).translate(0, .152, -.72);
  part(parts, blanket, '#9c8e6b');
  const litter = object(parts, 'Rescue litter', .97);
  litter.position.set(base.x / METRE + 1.12, 0, base.y / METRE - 2.12);
  litter.rotation.y = -.10;
  litter.updateMatrix();
  litter.matrixAutoUpdate = false;
  return litter;
}
