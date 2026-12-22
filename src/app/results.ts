import type { RunResult } from '../core/types.ts';

type ResultFacts = Readonly<Pick<RunResult, 'mission' | 'seconds' | 'kills' | 'damageTaken'>>;

export type ResultView = ResultFacts & (
  | { readonly kind: 'won'; readonly stars: number; readonly coins: number }
  | { readonly kind: 'lost' }
);

export function resultView({ mission, seconds, kills, damageTaken, won, stars }: Readonly<RunResult>, coins = 0): ResultView {
  const facts = { mission, seconds, kills, damageTaken };
  return won ? { ...facts, kind: 'won', stars, coins } : { ...facts, kind: 'lost' };
}
