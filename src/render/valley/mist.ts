import { relief } from './land-relief.ts';

/** Bounded volumes in world metres, in far-to-near blend order. */
export function saddleBanks(width: number, depth: number) {
  return [
    { offset: 1.5, z: -119, halfWidth: 26, halfHeight: 3.5, halfDepth: 30 },
    { offset: -4.2, z: -83, halfWidth: 22, halfHeight: 2.8, halfDepth: 26 },
    { offset: 3.8, z: -46, halfWidth: 19, halfHeight: 2.5, halfDepth: 20 },
  ].map(({ offset, ...bank }) => {
    const x = width / 2 + offset;
    return { ...bank, x, y: relief(x, bank.z, width, depth) + .7 * bank.halfHeight };
  });
}
