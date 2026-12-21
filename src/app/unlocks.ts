import { loadoutFor, STAR_UNLOCKS } from '../core/data/missions.ts';
import type { Loadout, Reward } from '../core/types.ts';
import { totalStars, wonIds } from './progress.ts';
import type { Save } from './save.ts';

type Progress = Pick<Save, 'stars'>;

export function equipmentFor(save: Progress): Loadout {
  return loadoutFor(wonIds(save), totalStars(save));
}

type Milestone = { stars: number; remaining: number; reward: Reward };

export function nextMilestone(save: Progress): Milestone | null {
  const total = totalStars(save);
  const next = STAR_UNLOCKS.find(item => item.stars > total);
  return next ? { ...next, remaining: next.stars - total } : null;
}
