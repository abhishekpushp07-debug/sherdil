import type { MissionDef } from '../core/types.ts';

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
