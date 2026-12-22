import { MeshStandardMaterial } from 'three';
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js';
import { grain, tile } from './land-grain.ts';
import { smooth } from './land-noise.ts';

// One paint mask for the whole supply batch. The faces have a recessed seam,
// scuffed edges and a dirt line that breaks up before reaching the handle.
export function fieldCase() {
  const geometry = new RoundedBoxGeometry(1, 1, 1, 1, .052);
  const map = grain(128, (u, v) => {
    const edge = Math.min(u, 1 - u, v, 1 - v);
    const grit = tile(u, v, 128), mottling = tile(u, v, 16);
    const rim = smooth((.054 - edge) * 38);
    const seam = smooth(1 - Math.abs(edge - .086) * 66);
    const mud = smooth((.26 - v + (mottling - .5) * .18) * 5);
    const scrape = smooth((tile(u * .21, v + .37 * u, 64) - .76) * 6);
    return .60 + .27 * grit + .22 * mottling + .17 * rim - .24 * seam
      - mud * (.11 + .28 * grit) + .24 * scrape;
  });
  const material = new MeshStandardMaterial({ map, roughness: .77, metalness: .17 });
  return { geometry, material };
}
