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

export function nextDay({ lastDay, streakDay }: DailyProgress): number {
  return lastDay !== null && Number.isInteger(streakDay) && streakDay > 0 && streakDay < DAILY_COINS.length
    ? streakDay + 1 : 1;
}

export function statusFor(daily: DailyProgress, today: string): DailyStatus {
  if (daily.lastDay !== null && today < daily.lastDay) return { kind: 'clockBack', lastDay: daily.lastDay };
  if (daily.lastDay === today) {
    const day = DAILY_COINS[daily.streakDay - 1] === undefined ? 1 : daily.streakDay;
    return { kind: 'claimed', day };
  }
  const day = nextDay(daily);
  return { kind: 'ready', day, coins: coinsForDay(day) };
}
