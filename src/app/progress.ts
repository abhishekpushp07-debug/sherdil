import { ENDLESS, MISSIONS } from '../core/data/missions.ts';
import type { Stats } from '../core/types.ts';

type StarProgress = { stars: Readonly<Record<number, number>> };

type Progress = {
  stars: Record<number, number>;
  best: Record<number, { seconds: number; kills: number }>;
  endlessBest: number;
};

type FinishedResult = Pick<Stats, 'kills' | 'byKind'> & {
  missionId: number;
  won: boolean;
  stars: number;
  seconds: number;
};

const missionIds = MISSIONS.map(({ id }) => id);

export function unlocked(save: StarProgress, id: number): boolean {
  if (id === ENDLESS.id) return (save.stars[10] ?? 0) > 0;
  return missionIds.includes(id) && (id === 1 || (save.stars[id - 1] ?? 0) > 0);
}

export function wonIds(save: StarProgress): number[] {
  return missionIds.filter((id) => (save.stars[id] ?? 0) > 0);
}

export function totalStars(save: StarProgress): number {
  return missionIds.reduce((total, id) => total + (save.stars[id] ?? 0), 0);
}

export function recordResult(save: Progress, { missionId, won, stars, seconds, kills }: FinishedResult): void {
  if (missionId === ENDLESS.id) {
    save.endlessBest = Math.max(save.endlessBest, seconds);
    return;
  }
  if (!missionIds.includes(missionId)) return;

  const previous = save.best[missionId];
  // Zero denotes a mission with no completion time yet.
  let bestSeconds = previous?.seconds ?? 0;
  if (won) {
    save.stars[missionId] = Math.max(save.stars[missionId] ?? 0, stars);
    bestSeconds = bestSeconds > 0 ? Math.min(bestSeconds, seconds) : seconds;
  }
  save.best[missionId] = { seconds: bestSeconds, kills: Math.max(previous?.kills ?? 0, kills) };
}
