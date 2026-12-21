// Seeded random numbers (mulberry32). The core never calls Math.random or Date.
export type Rng = { s: number };

export const rngNew = (seed: number): Rng => ({ s: seed >>> 0 });

export function rnd(r: Rng): number {
  r.s = (r.s + 0x6d2b79f5) >>> 0;
  let t = r.s;
  t = Math.imul(t ^ (t >>> 15), t | 1);
  t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
  return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
}

export const rndRange = (r: Rng, a: number, b: number): number => a + (b - a) * rnd(r);
export const rndInt = (r: Rng, n: number): number => Math.floor(rnd(r) * n);

export function pick<T>(r: Rng, xs: readonly T[]): T {
  const x = xs[rndInt(r, xs.length)];
  if (x === undefined) throw new Error('pick: empty list');
  return x;
}
