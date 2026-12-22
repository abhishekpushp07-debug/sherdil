import {
  DataTexture, DynamicDrawUsage, InstancedBufferAttribute, LinearFilter, LinearMipmapLinearFilter,
  MeshStandardMaterial, PlaneGeometry, SRGBColorSpace,
} from 'three';
import { DT } from '../../core/data/arsenal.ts';
import { hash, noise, smooth } from './land-noise.ts';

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
    const fleck = hash(col, row) - .5;
    const snow = noise(x * 166, z * 174) - .5;
    const fracture = noise(x * 91 + 2.5, z * 68) - .5;
    const edge = borderDistance(x, z) + fracture * .014;
    const fill = smooth((.009 - edge) / .022);
    const pressure = packedTread(x + snow * .006, z + fracture * .012);
    const crumble = smooth((.013 - Math.abs(edge + .001)) / .013) * smooth((snow + fleck * .43 - .13) / .32);
    const tone = 22 * snow + 12 * fleck + 37 * crumble;
    const index = 4 * (row * columns + col);
    pixels[index] = 147 - 57 * pressure + tone;
    pixels[index + 1] = 160 - 53 * pressure + tone;
    pixels[index + 2] = 168 - 48 * pressure + tone;
    pixels[index + 3] = 255 * (fill * (.36 + .29 * pressure) * (1 + .22 * snow + .13 * fleck) + .13 * crumble);
  }
  return pixels;
}

let stampPixels: Uint8Array<ArrayBuffer> | undefined;

export function bootImpression(slots: number, blizzard = false) {
  const geometry = new PlaneGeometry(width, length).rotateX(-Math.PI / 2);
  const birth = new InstancedBufferAttribute(new Float32Array(slots), 1).setUsage(DynamicDrawUsage);
  geometry.setAttribute('impressionBirth', birth);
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
  const time = { value: 0 }, settle = { value: (blizzard ? 11 : 30) / DT };
  material.onBeforeCompile = shader => {
    shader.uniforms.impressionTick = time;
    shader.uniforms.impressionSettle = settle;
    // Let loose snow fill the edges while keeping old tread visible. Settling
    // changes opacity only, so a stationary foot leaves the print in place.
    shader.vertexShader = `attribute float impressionBirth;
uniform float impressionTick, impressionSettle;
varying float impressionVisibility;
` + shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
impressionVisibility = 1. - .47 * smoothstep(.2 * impressionSettle, impressionSettle, impressionTick - impressionBirth);`);
    shader.fragmentShader = 'varying float impressionVisibility;\n' + shader.fragmentShader.replace('#include <map_fragment>',
      '#include <map_fragment>\ndiffuseColor.a *= impressionVisibility;');
  };
  return {
    geometry, material,
    age(tick: number) { time.value = tick; },
    stamp(index: number, tick: number) {
      birth.setX(index, tick);
      birth.needsUpdate = true;
    },
  };
}
