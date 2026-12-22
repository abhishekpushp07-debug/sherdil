import rewards from '../../design/daily.json' with { type: 'json' };

export const DAILY_COINS: readonly number[] = Object.freeze(
  [...rewards].sort((a, b) => a.day - b.day).map(({ coins }) => coins),
);

export function coinsForDay(day: number): number {
  return DAILY_COINS[day - 1] ?? DAILY_COINS[0]!;
}
