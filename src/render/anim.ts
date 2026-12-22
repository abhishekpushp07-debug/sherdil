/** A one-off animation, clamped to its visible lifetime. */
export function progress(age: number, duration: number): number {
  if (!(age > 0)) return 0;
  return duration > 0 ? Math.min(1, age / duration) : 1;
}

/** A looping animation, starting at zero at the beginning of each period. */
export function cycle(t: number, period: number): number {
  if (!(period > 0) || !Number.isFinite(t)) return 0;
  const position = (t % period) / period;
  return position < 0 ? 1 + position : (position || 0);
}
