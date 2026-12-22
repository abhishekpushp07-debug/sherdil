import type { MissionDef } from '../core/types.ts';

export function winCoins(mission: Pick<MissionDef, 'coins'>, stars: number): number {
  return Math.round(mission.coins * (1 + 0.25 * stars));
}

export function killCoins(kills: number): number {
  return Math.floor(Math.max(0, kills) / 10);
}

export function lossCoins(mission: Pick<MissionDef, 'coins'>): number {
  return Math.round(mission.coins * 0.2);
}

export function coinsForRun(mission: Pick<MissionDef, 'coins'>, won: boolean, stars: number, kills: number): number {
  const base = won ? winCoins(mission, stars) : lossCoins(mission);
  return base + killCoins(kills);
}
