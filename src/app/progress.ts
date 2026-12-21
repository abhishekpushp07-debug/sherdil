import { ENDLESS, MISSIONS } from '../core/data/missions.ts';

type StarProgress = { stars: Readonly<Record<number, number>> };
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
