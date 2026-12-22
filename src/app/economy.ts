import type { MissionDef } from '../core/types.ts';

export function winCoins(mission: Pick<MissionDef, 'coins'>, stars: number): number {
  return Math.round(mission.coins * (1 + 0.25 * stars));
}
