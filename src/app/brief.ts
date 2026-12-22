import type { MissionDef } from '../core/types.ts';
import { cardName } from '../render/collection.ts';
import { clockText, numberText } from './format.ts';
import type { Save } from './save.ts';

type Translate = (key: string) => string;

export type StarGoals = [
  { kind: 'win' },
  { kind: 'time'; seconds: number } | { kind: 'kills'; kills: number },
  { kind: 'damage'; maxDamage: number },
];
export type StarGoal = StarGoals[number];

function usesKillTarget(objective: MissionDef['objective']): boolean {
  return objective.kind === 'survive' || objective.kind === 'hold';
}

export function starGoals({ objective, par }: MissionDef): StarGoals {
  return [
    { kind: 'win' },
    usesKillTarget(objective) ? { kind: 'kills', kills: par.kills } : { kind: 'time', seconds: par.seconds },
    { kind: 'damage', maxDamage: par.hpLoss },
  ];
}

export function goalText(goal: StarGoal, t: Translate): string {
  switch (goal.kind) {
    case 'win': return t('star.win');
    case 'kills': return `${t('brief.star.kills')} ${numberText(goal.kills)}`;
    case 'time': return `${t('brief.star.time')} ${clockText(goal.seconds)}`;
    case 'damage': return `${t('brief.star.hp')} ${numberText(goal.maxDamage)}`;
  }
}

export function rewardLine({ reward }: Pick<MissionDef, 'reward'>, stars: number, t: Translate): string {
  if (stars > 0) return t('brief.earned');
  switch (reward.kind) {
    case 'weapon':
    case 'passive': return cardName(t(`card.${reward.id}`));
    case 'saathi': return reward.kinds.map(kind => cardName(t(`card.saathi.${kind}`))).join(' · ');
    case 'mode': return t('menu.endless');
    case 'coins': return `${numberText(reward.amount)} ${t('reward.coins')}`;
  }
}

export function bestLine(mission: MissionDef, save: Pick<Save, 'best' | 'stars'>, t: Translate): string | null {
  const best = save.best[mission.id];
  if (!best) return null;
  const hasTime = best.seconds > 0;
  if (usesKillTarget(mission.objective)) {
    const won = hasTime || (save.stars[mission.id] ?? 0) > 0;
    return won ? `${t('brief.best.kills')} ${numberText(best.kills)}` : null;
  }
  return hasTime ? `${t('brief.best.time')} ${clockText(best.seconds)}` : null;
}
