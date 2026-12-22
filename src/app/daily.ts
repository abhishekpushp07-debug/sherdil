import rewards from '../../design/daily.json' with { type: 'json' };
import { awardClaim, type MedalId } from './medals.ts';
import { addCoins, writeSave, type Save } from './save.ts';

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

type PaidClaim = { kind: 'paid'; save: Save; day: number; coins: number };
type RefusedClaim = { kind: 'refused'; save: Save; status: DailyStatus };
export type DailyClaim = PaidClaim | RefusedClaim;

export function claim(save: Save, today: string): DailyClaim {
  const status = statusFor(save.daily, today);
  if (status.kind !== 'ready') return { kind: 'refused', save, status };

  const claims = save.daily.claims + 1;
  const { day, coins } = status;
  const credited = addCoins(save, coins);
  if (credited === save || !Number.isSafeInteger(claims)) return { kind: 'refused', save, status };

  return {
    kind: 'paid', day, coins,
    save: { ...credited, daily: { ...save.daily, lastDay: today, streakDay: day, claims } },
  };
}

export type SavedDailyClaim =
  | (PaidClaim & { earned: readonly MedalId[] })
  | RefusedClaim
  | { kind: 'write-failed'; save: Save };

export function claimAndSave(storage: Parameters<typeof writeSave>[0], save: Save, today: string,
  nowIso = save.updatedAt,
): SavedDailyClaim {
  const result = claim(save, today);
  if (result.kind === 'refused') return result;

  const { save: awarded, earned } = awardClaim(result.save, today);
  if (writeSave(storage, awarded, nowIso).kind !== 'ok') return { kind: 'write-failed', save };
  return { ...result, save: awarded, earned };
}
