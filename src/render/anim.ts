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

export function walkBob(t: number, moving: boolean): number {
  return moving ? Math.sin(cycle(t, 0.35) * 2 * Math.PI) : 0;
}

const TWO_TICKS = 2 / 30;

export function recoil(age: number): number {
  return age >= 0 && age < TWO_TICKS ? 3 : 0;
}

export function hitPush(age: number): number {
  return age >= 0 && age < TWO_TICKS ? 2 : 0;
}

export const FALL_SECONDS = 0.25;

export function fallPose(age: number): { scale: number; alpha: number } {
  const fraction = progress(age, FALL_SECONDS);
  return { scale: 1 - 0.4 * fraction, alpha: 1 - fraction };
}

export function crateBob(t: number, x: number): number {
  return -2 * Math.cos(t * 4 + x * 0.01);
}

/** Strength of the night shade during a field flare. */
export function flareShade(flareLeft: number, flareFor: number): number {
  if (!(flareLeft > 0)) return 1;
  const rise = progress(flareFor - flareLeft, 0.3);
  const fade = progress(flareLeft, 0.6);
  return 1 - Math.min(rise, fade);
}

const STAR_INTERVAL = 0.4;
const STAR_POP_SECONDS = 0.3;

export function starPop(t: number, index: number): number {
  const half = STAR_POP_SECONDS / 2;
  const elapsed = t - STAR_INTERVAL * (index + 1);
  if (elapsed <= half) return 1.2 * progress(elapsed, half);
  return 1.2 - 0.2 * progress(elapsed - half, half);
}

export function starsPopping(t: number, count: number): boolean {
  return count > 0 && t < STAR_INTERVAL * count + STAR_POP_SECONDS;
}
