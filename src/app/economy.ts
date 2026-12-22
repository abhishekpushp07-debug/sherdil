import { ENDLESS } from '../core/data/missions.ts';
import { clamp } from '../core/geom.ts';
import type { MissionDef } from '../core/types.ts';
import { addCoins, type Save } from './save.ts';

const coinFormatter = new Intl.NumberFormat('en-US', { maximumFractionDigits: 0 });

function nonnegativeCoins(coins: number): number {
  return Number.isFinite(coins) ? Math.max(0, coins) : 0;
}

export function winCoins(mission: Pick<MissionDef, 'coins'>, stars: number): number {
  if (!Number.isFinite(stars)) return 0;
  return nonnegativeCoins(Math.round(mission.coins * (1 + 0.25 * clamp(stars, 0, 3))));
}

export function killCoins(kills: number): number {
  return nonnegativeCoins(Math.floor(kills / 10));
}

export function lossCoins(mission: Pick<MissionDef, 'coins'>): number {
  return nonnegativeCoins(Math.round(mission.coins * 0.2));
}

export function coinsForRun(mission: Pick<MissionDef, 'id' | 'coins'>, won: boolean, stars: number, kills: number, seconds = 0): number {
  if (mission.id === ENDLESS.id) return endlessTimeCoins(seconds);
  if (!Number.isFinite(mission.coins) || !Number.isFinite(kills) || (won && !Number.isFinite(stars))) return 0;
  const base = won ? winCoins(mission, stars) : lossCoins(mission);
  return nonnegativeCoins(base + killCoins(kills));
}

export function endlessCoins(kills: number): number {
  return killCoins(kills);
}

export function endlessTimeCoins(seconds: number): number {
  return nonnegativeCoins(Math.floor(seconds / 2));
}

export function firstStarBonus(previousStars: number, stars: number): number {
  if (!Number.isFinite(previousStars) || !Number.isFinite(stars)) return 0;
  const before = clamp(Math.floor(previousStars), 0, 3);
  const after = clamp(Math.floor(stars), 0, 3);
  return Math.max(0, after - before) * 50;
}

export function settle(saveBefore: Save, mission: Pick<MissionDef, 'id' | 'coins' | 'reward'>, won: boolean, stars: number, kills: number, seconds = 0): {
  save: Save;
  earned: number;
  runCoins: number;
  starBonus: number;
  missionBonus: number;
} {
  const runCoins = coinsForRun(mission, won, stars, kills, seconds);
  const previousStars = saveBefore.stars[mission.id] ?? 0;
  const starBonus = won && mission.id !== ENDLESS.id ? firstStarBonus(previousStars, stars) : 0;
  const reward = mission.reward;
  const missionBonus = starBonus > 0 && previousStars === 0 && reward.kind === 'coins' ? nonnegativeCoins(reward.amount) : 0;
  const earned = runCoins + starBonus + missionBonus;
  const coins = Number.isSafeInteger(saveBefore.coins) ? Math.max(0, saveBefore.coins) : 0;
  const balance = coins === saveBefore.coins ? saveBefore : { ...saveBefore, coins };
  const save = addCoins(balance, earned);
  if (save === balance) return { save, earned: 0, runCoins: 0, starBonus: 0, missionBonus: 0 };
  return { save, earned, runCoins, starBonus, missionBonus };
}

export function doubleCoins(save: Save, earned: number, alreadyDoubled: boolean): { save: Save; doubled: boolean } {
  if (alreadyDoubled) return { save, doubled: true };
  const next = addCoins(save, earned);
  return { save: next, doubled: next !== save };
}

export function formatCoins(coins: number): string {
  return coinFormatter.format(Math.floor(nonnegativeCoins(coins)));
}
