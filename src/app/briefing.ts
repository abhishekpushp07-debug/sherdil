import { ENDLESS, missionById } from '../core/data/missions.ts';
import type { MissionDef } from '../core/types.ts';
import { unlocked } from './progress.ts';
import type { Save } from './save.ts';

type BriefingSave = Pick<Save, 'stars' | 'best' | 'endlessBest'>;

export type MissionBrief = { mission: MissionDef } & (
  | { kind: 'mission'; stars: number; best: Readonly<Save['best'][number]> | null }
  | { kind: 'endless'; endlessBest: number }
);

export function getBriefing(save: BriefingSave, id: number): MissionBrief | null {
  if (!unlocked(save, id)) return null;
  const mission = missionById(id);
  if (id === ENDLESS.id) return { kind: 'endless', mission, endlessBest: save.endlessBest };
  return { kind: 'mission', mission, stars: save.stars[id] ?? 0, best: save.best[id] ?? null };
}
