import { DataTexture, LinearFilter, LinearMipmapLinearFilter, MeshStandardMaterial, PlaneGeometry, SRGBColorSpace } from 'three';
import { smooth } from './land-noise.ts';

const width = .184, length = .36;
const columns = 64, rows = 128;
const outline = [
  [-.032, -.145], [-.051, -.123], [-.061, -.091], [-.066, -.051], [-.058, -.01],
  [-.049, .027], [-.052, .075], [-.048, .113], [-.036, .143], [.032, .146],
  [.048, .12], [.053, .078], [.046, .041], [.048, .008], [.06, -.042],
  [.066, -.079], [.057, -.115], [.035, -.141], [.002, -.153],
] as const;

// These offsets match the alternating chevrons in the boot sole. The stamp
// is centred 65 mm in front of the ankle, rather than at the ankle pivot.
const lugs = [
  [-.186, .044, -.014], [-.142, .062, -.013], [-.099, .065, -.013],
  [-.056, .062, -.013], [.014, .061, .012], [.056, .046, .014],
] as const;

function borderDistance(x: number, z: number): number {
  let nearest = Infinity, inside = false;
  let prior: readonly [number, number] = outline[outline.length - 1]!;
  for (const point of outline) {
    const dx = prior[0] - point[0], dz = prior[1] - point[1];
    const along = Math.max(0, Math.min(1, ((x - point[0]) * dx + (z - point[1]) * dz) / (dx * dx + dz * dz)));
    nearest = Math.min(nearest, (x - point[0] - along * dx) ** 2 + (z - point[1] - along * dz) ** 2);
    if ((point[1] > z) !== (prior[1] > z) && x < point[0] + dx * (z - point[1]) / dz) inside = !inside;
    prior = point;
  }
  return Math.sqrt(nearest) * (inside ? -1 : 1);
}

function packedTread(x: number, z: number): number {
  let pressure = 0;
  for (const [centre, halfWidth, bend] of lugs) {
    const lateral = Math.abs(x) / halfWidth;
    if (lateral >= 1) continue;
    const fromLug = Math.abs(z - .065 - centre - bend * (1 - lateral));
    const across = smooth((1 - lateral) / .17);
    const along = smooth((.017 - fromLug) / .007);
    pressure = Math.max(pressure, across * along);
  }
  return pressure;
}

function stampTexture(): Uint8Array<ArrayBuffer> {
  const pixels = new Uint8Array(columns * rows * 4);
  for (let row = 0; row < rows; row++) for (let col = 0; col < columns; col++) {
    const x = ((col + .5) / columns - .5) * width;
    const z = (.5 - (row + .5) / rows) * length;
    const edge = borderDistance(x, z);
    const fill = smooth((.012 - edge) / .025);
    const pressure = packedTread(x, z);
    const index = 4 * (row * columns + col);
    pixels[index] = 159 - 67 * pressure;
    pixels[index + 1] = 171 - 60 * pressure;
    pixels[index + 2] = 177 - 54 * pressure;
    pixels[index + 3] = 255 * fill * (.35 + .32 * pressure);
  }
  return pixels;
}

let stampPixels: Uint8Array<ArrayBuffer> | undefined;

export function bootImpression() {
  const geometry = new PlaneGeometry(width, length).rotateX(-Math.PI / 2);
  const map = new DataTexture(stampPixels ??= stampTexture(), columns, rows);
  map.colorSpace = SRGBColorSpace;
  map.generateMipmaps = true;
  map.minFilter = LinearMipmapLinearFilter;
  map.magFilter = LinearFilter;
  map.needsUpdate = true;
  const material = new MeshStandardMaterial({
    map, transparent: true, depthWrite: false, roughness: 1,
    polygonOffset: true, polygonOffsetFactor: -1, polygonOffsetUnits: -1,
  });
  return { geometry, material };
}
