import { WEAPON_IDS } from '../core/data/arsenal.ts';
import { MISSIONS } from '../core/data/missions.ts';
import { clamp } from '../core/geom.ts';
import type { Reward, RunResult, WeaponId } from '../core/types.ts';
import { starGoals } from './brief.ts';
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
const COIN_SECONDS = 0.8;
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

export function coinsShown(total: number, stars: number, elapsedSeconds: number, skipped = false): number {
  if (!Number.isFinite(total) || total < 1) return 0;
  const coins = Math.floor(total);
  if (skipped) return coins;
  const countSeconds = elapsedSeconds - starCount(stars) * STAR_SECONDS;
  if (!(countSeconds > 0)) return 0;
  if (countSeconds >= COIN_SECONDS - TIME_EPSILON) return coins;
  return Math.floor(coins * countSeconds / COIN_SECONDS + TIME_EPSILON);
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

type PreviousBest = Readonly<{ seconds: number | null; kills: number | null }>;
type RecordRun = Readonly<Pick<RunResult, 'mission' | 'seconds' | 'kills' | 'won'>>;

export function newBest(previous: PreviousBest | null | undefined, run: RecordRun): 'seconds' | 'kills' | null {
  const mission = MISSIONS.find(({ id }) => id === run.mission);
  if (!mission) return null;
  const beforeSeconds = previous?.seconds ?? 0;
  const firstWin = run.won && beforeSeconds <= 0;
  if (starGoals(mission)[1].kind === 'kills') {
    return firstWin || run.kills > (previous?.kills ?? 0) ? 'kills' : null;
  }
  return run.won && (firstWin || run.seconds < beforeSeconds) ? 'seconds' : null;
}

export function newStarBonus(previousStars: number, stars: number): { count: number; coins: number } {
  const count = Math.max(0, starCount(stars) - starCount(previousStars));
  return { count, coins: count * 50 };
}

export function topWeapons(damage: Readonly<Partial<Record<WeaponId, number>>>): { key: string; value: number }[] {
  // Preserve the game's slot order when two totals match.
  return WEAPON_IDS.map(id => ({ key: 'card.' + id, value: damage[id] ?? 0 }))
    .filter(({ value }) => Number.isFinite(value) && Math.round(value) > 0)
    .sort((a, b) => b.value - a.value)
    .slice(0, 3)
    .map(({ key, value }) => ({ key, value: Math.round(value) }));
}

export function shortName(label: string): string {
  const split = label.indexOf(':');
  return (split < 0 ? label : label.slice(0, split)).trim();
}
