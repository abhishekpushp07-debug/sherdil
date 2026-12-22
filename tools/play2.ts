// Bound both the result allocation and the number of runs requested at once.
const MAX_SEEDS = 10_000;

export function parseSeeds(text: string): number[] | null {
  const match = /^([0-9]+)(?:-([0-9]+))?$/.exec(text);
  if (match?.[0] !== text) return null;

  const start = Number(match[1]);
  const end = match[2] === undefined ? start : Number(match[2]);
  if (!Number.isSafeInteger(start) || !Number.isSafeInteger(end) || end < start || end - start >= MAX_SEEDS) {
    return null;
  }
  return Array.from({ length: end - start + 1 }, (_, offset) => start + offset);
}
