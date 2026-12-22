import { clamp } from '../core/geom.ts';
import type { Reward, RunResult } from '../core/types.ts';
import { clockText, numberText } from './format.ts';

type ResultFacts = Readonly<Pick<RunResult, 'mission' | 'seconds' | 'kills' | 'damageTaken'>>;

export type ResultView = ResultFacts & (
  | { readonly kind: 'won'; readonly stars: number; readonly coins: number }
  | { readonly kind: 'lost' }
);

export function resultView({ mission, seconds, kills, damageTaken, won, stars }: Readonly<RunResult>, coins = 0): ResultView {
  const facts = { mission, seconds, kills, damageTaken };
  return won ? { ...facts, kind: 'won', stars, coins } : { ...facts, kind: 'lost' };
}

const STAR_SECONDS = 0.4;
const TIME_EPSILON = 1e-9;

function starCount(stars: number): number {
  return Number.isNaN(stars) ? 0 : clamp(Math.floor(stars), 0, 3);
}

export function starsShown(stars: number, elapsedSeconds: number): number {
  if (!(elapsedSeconds > 0)) return 0;
  return Math.min(starCount(stars), Math.floor((elapsedSeconds + TIME_EPSILON) / STAR_SECONDS));
}

export type StarCue = { readonly step: 0 | 1 | 2 };
const STAR_STEPS = [0, 1, 2] as const;

export function starCues(before: number, after: number): StarCue[] {
  return STAR_STEPS.slice(starCount(before), starCount(after)).map(step => ({ step }));
}

export type StatRow = {
  readonly key: 'result.kills' | 'result.time' | 'result.hurt';
  readonly value: string;
};

export function statRows(view: ResultView): readonly StatRow[] {
  return [
    { key: 'result.kills', value: numberText(view.kills) },
    { key: 'result.time', value: clockText(view.seconds) },
    { key: 'result.hurt', value: numberText(view.damageTaken) },
  ];
}

export function coinsShown(total: number, stars: number, elapsedSeconds: number): number {
  const countSeconds = elapsedSeconds - starCount(stars) * STAR_SECONDS;
  if (!Number.isFinite(total) || total < 1 || !(countSeconds > 0)) return 0;
  const coins = Math.floor(total);
  if (countSeconds >= 1 - TIME_EPSILON) return coins;
  return Math.floor(coins * countSeconds + TIME_EPSILON);
}

export function rewardLine(reward: Reward, alreadyWon: boolean): readonly string[] | null {
  if (alreadyWon) return null;
  switch (reward.kind) {
    case 'weapon':
    case 'passive': return [`card.name.${reward.id}`];
    case 'saathi': return reward.kinds.map(kind => `card.name.saathi.${kind}`);
    case 'mode': return ['menu.endless'];
    case 'coins': return null;
  }
}
