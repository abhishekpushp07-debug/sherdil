import { ENDLESS, missionById } from '../core/data/missions.ts';
import type { MissionDef, Modifiers } from '../core/types.ts';
import { unlocked } from './progress.ts';
import type { Save } from './save.ts';

type BriefingSave = Pick<Save, 'stars' | 'best' | 'endlessBest'>;

type StarCriteria = [
  { kind: 'win' },
  { kind: 'time'; seconds: number } | { kind: 'kills'; kills: number },
  { kind: 'damage'; maxDamage: number },
];

type BriefObjective =
  | { kind: 'survive'; seconds: number }
  | { kind: 'deliver'; stopCount: number; holdSeconds: number }
  | { kind: 'destroy' | 'boss'; targetCount: number }
  | { kind: 'rescue'; casualtyCount: number; liftSeconds: number }
  | { kind: 'hold'; seconds: number; failAtLeaks: number; graceSeconds: number }
  | { kind: 'climb' };

export type MissionBrief = { mission: MissionDef; hazards: (keyof Modifiers)[] } & (
  | {
    kind: 'mission';
    stars: number;
    best: Readonly<Save['best'][number]> | null;
    starCriteria: StarCriteria;
    objective: BriefObjective;
  }
  | { kind: 'endless'; endlessBest: number; starCriteria: null; objective: { kind: 'endless' } }
);

function starCriteria({ objective, par }: MissionDef): StarCriteria {
  const fixedClock = objective.kind === 'survive' || objective.kind === 'hold';
  return [
    { kind: 'win' },
    fixedClock ? { kind: 'kills', kills: par.kills } : { kind: 'time', seconds: par.seconds },
    { kind: 'damage', maxDamage: par.hpLoss },
  ];
}

function describeObjective({ objective, placed }: MissionDef): BriefObjective {
  switch (objective.kind) {
    case 'survive': return { kind: 'survive', seconds: objective.seconds };
    case 'deliver': return { kind: 'deliver', stopCount: objective.stops.length, holdSeconds: objective.holdSeconds };
    case 'destroy':
    case 'boss': return { kind: objective.kind, targetCount: placed.filter(({ target }) => target).length };
    case 'rescue': return { kind: 'rescue', casualtyCount: objective.casualties.length, liftSeconds: objective.liftSeconds };
    case 'hold': return { kind: 'hold', seconds: objective.seconds, failAtLeaks: objective.maxLeaks, graceSeconds: objective.graceSeconds };
    case 'climb': return { kind: 'climb' };
  }
}

export function getBriefing(save: BriefingSave, id: number): MissionBrief | null {
  if (!unlocked(save, id)) return null;
  const mission = missionById(id);
  const hazards = (Object.keys(mission.modifiers) as (keyof Modifiers)[]).filter((key) => mission.modifiers[key]);
  if (id === ENDLESS.id) {
    return { kind: 'endless', mission, hazards, endlessBest: save.endlessBest, starCriteria: null, objective: { kind: 'endless' } };
  }
  return {
    kind: 'mission', mission, hazards, stars: save.stars[id] ?? 0, best: save.best[id] ?? null,
    starCriteria: starCriteria(mission), objective: describeObjective(mission),
  };
}
