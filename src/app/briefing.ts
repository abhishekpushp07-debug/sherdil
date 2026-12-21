import { ENDLESS, missionById } from '../core/data/missions.ts';
import type { MissionDef } from '../core/types.ts';
import { unlocked } from './progress.ts';
import type { Save } from './save.ts';

type BriefingSave = Pick<Save, 'stars' | 'best' | 'endlessBest'>;

type StarCriteria = [
  { kind: 'win' },
  { kind: 'time'; seconds: number } | { kind: 'kills'; kills: number },
  { kind: 'damage'; maxDamage: number },
];

export type MissionBrief = { mission: MissionDef } & (
  | { kind: 'mission'; stars: number; best: Readonly<Save['best'][number]> | null; starCriteria: StarCriteria }
  | { kind: 'endless'; endlessBest: number; starCriteria: null }
);

function starCriteria({ objective, par }: MissionDef): StarCriteria {
  const fixedClock = objective.kind === 'survive' || objective.kind === 'hold';
  return [
    { kind: 'win' },
    fixedClock ? { kind: 'kills', kills: par.kills } : { kind: 'time', seconds: par.seconds },
    { kind: 'damage', maxDamage: par.hpLoss },
  ];
}

export function getBriefing(save: BriefingSave, id: number): MissionBrief | null {
  if (!unlocked(save, id)) return null;
  const mission = missionById(id);
  if (id === ENDLESS.id) return { kind: 'endless', mission, endlessBest: save.endlessBest, starCriteria: null };
  return { kind: 'mission', mission, stars: save.stars[id] ?? 0, best: save.best[id] ?? null, starCriteria: starCriteria(mission) };
}
