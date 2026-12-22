import { ENDLESS, loadoutFor, missionById, MISSIONS, STAR_UNLOCKS } from '../core/data/missions.ts';
import type { EnemyKind, Loadout, Reward, RunResult, SaathiKind, Stats } from '../core/types.ts';
import { finishMission, recordBest, type Save } from './save.ts';

type StarProgress = { stars: Readonly<Record<number, number>> };

type Progress = {
  stars: Record<number, number>;
  best: Record<number, { seconds: number; kills: number }>;
  endlessBest: number;
  totals: Pick<Stats, 'kills' | 'byKind'> & { runs: number; wins: number; seconds: number };
};

type FinishedResult = Pick<Stats, 'kills' | 'byKind'> & {
  missionId: number;
  won: boolean;
  stars: number;
  seconds: number;
};

const missionIds = MISSIONS.map(({ id }) => id);

export type Unlock = Exclude<Reward, { kind: 'coins' | 'saathi' }> | { readonly kind: 'saathi'; readonly id: SaathiKind };

function rewardUnlocks(reward: Reward): Unlock[] {
  switch (reward.kind) {
    case 'coins': return [];
    case 'saathi': return reward.kinds.map((id) => ({ kind: 'saathi', id }));
    case 'weapon':
    case 'passive':
    case 'mode': return [{ ...reward }];
  }
}

export function popupNext(queue: readonly Unlock[]): { item: Unlock; rest: readonly Unlock[] } | null {
  const item = queue[0];
  return item ? { item, rest: queue.slice(1) } : null;
}

export function unlockKey(item: Unlock): string {
  switch (item.kind) {
    case 'weapon':
    case 'passive': return `card.${item.id}`;
    case 'saathi': return `card.saathi.${item.id}`;
    case 'mode': return 'menu.endless';
  }
}

type MissionResult = Readonly<Pick<RunResult, 'mission' | 'won' | 'stars' | 'seconds' | 'kills'>>;

export function applyResult(save: Save, run: MissionResult): { save: Save; unlocked: Unlock[] } {
  if (run.mission === ENDLESS.id && Number.isFinite(run.seconds)) {
    const endlessBest = Math.max(save.endlessBest, run.seconds);
    return { save: { ...save, endlessBest }, unlocked: [] };
  }
  if (!run.won || !missionIds.includes(run.mission)) return { save: { ...save }, unlocked: [] };
  const before = save.stars[run.mission] ?? 0;
  const bestStars = Math.max(before, run.stars);
  const stars = { ...save.stars, [run.mission]: bestStars };
  const unlocked = before === 0 && bestStars > 0 ? rewardUnlocks(missionById(run.mission).reward) : [];
  const next = recordBest({ ...save, stars }, run.mission, run.seconds, run.kills, true);
  if (bestStars > before) {
    const previousTotal = totalStars(save);
    const nextTotal = totalStars(next);
    for (const { stars: threshold, reward } of STAR_UNLOCKS) {
      if (previousTotal < threshold && threshold <= nextTotal) unlocked.push(...rewardUnlocks(reward));
    }
  }
  return { save: next, unlocked };
}

export function unlocked(save: StarProgress, id: number): boolean {
  if (id === ENDLESS.id) return endlessOpen(save);
  return missionOpen(save, id);
}

export function missionOpen(save: StarProgress, id: number): boolean {
  if (!missionIds.includes(id)) return false;
  if (id > 10 && !endlessOpen(save)) return false;
  return id === 1 || (save.stars[id - 1] ?? 0) > 0;
}

export function partTwoOpen(save: StarProgress): boolean {
  return missionOpen(save, 11);
}

export function wonIds(save: StarProgress): number[] {
  return missionIds.filter((id) => (save.stars[id] ?? 0) > 0);
}

export function totalStars(save: StarProgress): number {
  return missionIds.reduce((total, id) => total + (save.stars[id] ?? 0), 0);
}

export function loadoutForSave(save: StarProgress): Loadout {
  return loadoutFor(wonIds(save), totalStars(save));
}

export function recordResult(save: Progress, { missionId, won, stars, seconds, kills, byKind }: FinishedResult): void {
  const endless = missionId === ENDLESS.id;
  if (!endless && !missionIds.includes(missionId)) return;

  const { totals } = save;
  totals.runs++;
  if (won) totals.wins++;
  totals.seconds += seconds;
  totals.kills += kills;
  for (const kind of Object.keys(totals.byKind) as EnemyKind[]) totals.byKind[kind] += byKind[kind];

  if (endless) {
    save.endlessBest = Math.max(save.endlessBest, seconds);
    return;
  }

  const previous = save.best[missionId];
  // Zero denotes a mission with no completion time yet.
  let bestSeconds = previous?.seconds ?? 0;
  if (won) {
    save.stars[missionId] = Math.max(save.stars[missionId] ?? 0, stars);
    bestSeconds = bestSeconds > 0 ? Math.min(bestSeconds, seconds) : seconds;
  }
  save.best[missionId] = { seconds: bestSeconds, kills: Math.max(previous?.kills ?? 0, kills) };
}

export function endlessOpen(save: StarProgress): boolean {
  return (save.stars[10] ?? 0) >= 1;
}

export function endMission(save: Save, run: MissionResult, byKind: Readonly<Stats['byKind']>): {
  save: Save; unlocked: Unlock[];
} {
  // Unlocks are a difference against the old save. finishMission commits the
  // same progression plus totals and kill records, including those from losses.
  const { unlocked } = applyResult(save, run);
  const next = finishMission(save, { ...run, missionId: run.mission }, byKind);
  return { save: next, unlocked: next === save ? [] : unlocked };
}
