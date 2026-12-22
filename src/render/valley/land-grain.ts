import { DataTexture, LinearFilter, LinearMipmapLinearFilter, RepeatWrapping } from 'three';
import { noise, smooth } from './land-noise.ts';

// Periodic value noise lets the procedural mineral grain wrap at every octave.
export function tile(u: number, v: number, count: number): number {
  return noise(u * count, v * count, count - 1);
}

export function grain(size: number, sample: (u: number, v: number) => number): DataTexture {
  const data = new Uint8Array(size * size * 4);
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      const i = 4 * (x + y * size);
      const shade = Math.min(255, Math.max(0, Math.round(sample(x / size, y / size) * 255)));
      data[i] = data[i + 1] = data[i + 2] = shade;
      data[i + 3] = 255;
    }
  }
  const map = new DataTexture(data, size, size);
  map.wrapS = map.wrapT = RepeatWrapping;
  map.generateMipmaps = true;
  map.minFilter = LinearMipmapLinearFilter;
  map.magFilter = LinearFilter;
  map.needsUpdate = true;
  return map;
}

export function granite(): DataTexture {
  return grain(256, (u, v) => {
    const fleck = tile(u, v, 128);
    const grit = tile(u, v, 64);
    const vein = tile(u, v, 16) + grit * .36 + fleck * .18;
    const warp = .17 * tile(u, v, 4) + .052 * vein;
    // Bedding runs across the face, interrupted by steeper fracture lines.
    const layer = tile(u, 4 * v + warp, 4);
    const joint = tile(2 * u + v + warp * .55, v, 4);
    const crack = Math.min(Math.abs(layer - .45), 1.7 * Math.abs(joint - .67));
    const mica = smooth((vein - .9) * 4);
    const shade = .13 + .47 * fleck + .41 * grit + .09 * vein + .51 * mica;
    return shade * (.22 + .78 * smooth(14 * crack));
  });
}
