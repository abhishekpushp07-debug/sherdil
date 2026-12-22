import rewards from '../../design/daily.json' with { type: 'json' };
import type { Save } from './save.ts';

export const DAILY_COINS: readonly number[] = Object.freeze(
  [...rewards].sort((a, b) => a.day - b.day).map(({ coins }) => coins),
);

export function coinsForDay(day: number): number {
  return DAILY_COINS[day - 1] ?? DAILY_COINS[0]!;
}

type DailyProgress = Readonly<Pick<Save['daily'], 'lastDay' | 'streakDay'>>;

export type DailyStatus =
  | { kind: 'ready'; day: number; coins: number }
  | { kind: 'claimed'; day: number }
  | { kind: 'clockBack'; lastDay: string };

export function statusFor(daily: DailyProgress, today: string): DailyStatus {
  if (daily.lastDay === today) {
    const day = DAILY_COINS[daily.streakDay - 1] === undefined ? 1 : daily.streakDay;
    return { kind: 'claimed', day };
  }
  return { kind: 'ready', day: 1, coins: coinsForDay(1) };
}
