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
    const grain = tile(u, v, 128);
    const vein = tile(u, v, 16) + tile(u, v, 32) * .48 + tile(u, v, 64) * .21;
    const beds = tile(u, v, 4) * .12 + vein * .05;
    const layer = Math.abs(tile(u + v, 3 * v + beds, 8) - .5);
    return .52 + grain * .58 + .2 * vein - .45 * smooth(1 - layer * 7);
  });
}
