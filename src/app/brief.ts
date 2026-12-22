import type { MissionDef } from '../core/types.ts';
import { cardName } from '../render/collection.ts';
import { clockText, numberText } from './format.ts';

type Translate = (key: string) => string;

export type StarGoals = [
  { kind: 'win' },
  { kind: 'time'; seconds: number } | { kind: 'kills'; kills: number },
  { kind: 'damage'; maxDamage: number },
];
export type StarGoal = StarGoals[number];

export function starGoals({ objective, par }: MissionDef): StarGoals {
  const fixedClock = objective.kind === 'survive' || objective.kind === 'hold';
  return [
    { kind: 'win' },
    fixedClock ? { kind: 'kills', kills: par.kills } : { kind: 'time', seconds: par.seconds },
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
