import type { MissionDef } from '../core/types.ts';
import { clockText, numberText } from './format.ts';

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

export function goalText(goal: StarGoal, t: (key: string) => string): string {
  switch (goal.kind) {
    case 'win': return t('star.win');
    case 'kills': return `${t('brief.star.kills')} ${numberText(goal.kills)}`;
    case 'time': return `${t('brief.star.time')} ${clockText(goal.seconds)}`;
    case 'damage': return `${t('brief.star.hp')} ${numberText(goal.maxDamage)}`;
  }
}
