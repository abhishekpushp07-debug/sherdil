import { AIM_RANGE2 } from './data/index.ts';

export function rangeFactor(weapon: { r_opt: number; r_max: number }, metres: number, boost = 1): number {
  const { tail, cutoffExtension } = AIM_RANGE2;
  const { r_opt, r_max } = weapon;
  const extra = boost - 1;
  const optimal = r_opt + r_opt * extra;
  if (metres <= optimal) return 1;
  // Extend the base range before boosting to preserve the inclusive cutoff.
  const cutoff = (r_max + r_max * cutoffExtension) * boost;
  if (metres > cutoff) return 0;
  const maximum = r_max + r_max * extra;
  if (metres >= maximum) return tail;
  return 1 - (1 - tail) * (metres - optimal) / (maximum - optimal);
}
