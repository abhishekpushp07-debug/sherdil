// Seeded random numbers (mulberry32). The core never calls Math.random or Date.
export type Rng = { s: number };

/** Create mutable RNG state for a seed, as in `const r = rngNew(42)`. */
export const rngNew = (seed: number): Rng => ({ s: seed >>> 0 });

/** Advance `r` and draw a number in `[0, 1)`, as in `rnd(r)`. */
export function rnd(r: Rng): number {
  r.s = (r.s + 0x6d2b79f5) >>> 0;
  let t = r.s;
  t = Math.imul(t ^ (t >>> 15), t | 1);
  t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
  return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
}

/** Advance `r` and scale a draw between two ends. `rndRange(r, -5, 5)` draws from `[-5, 5)`. */
export const rndRange = (r: Rng, a: number, b: number): number => a + (b - a) * rnd(r);

/** Advance `r` and draw an integer below a positive limit. `rndInt(r, 3)` gives 0, 1 or 2. */
export const rndInt = (r: Rng, n: number): number => Math.floor(rnd(r) * n);

/** Advance `r` and choose an item. `pick(r, ['a', 'b'])` gives `'a'` or `'b'`. */
export function pick<T>(r: Rng, xs: readonly T[]): T {
  const x = xs[rndInt(r, xs.length)];
  if (x === undefined) throw new Error('pick: empty list');
  return x;
}
