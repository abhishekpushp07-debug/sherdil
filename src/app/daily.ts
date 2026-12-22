import rewards from '../../design/daily.json' with { type: 'json' };
import type { DailyNetResult, Net } from '../platform/net.ts';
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

function pay(save: Save, today: string, status: Extract<DailyStatus, { kind: 'ready' }>): DailyClaim {
  const claims = save.daily.claims + 1;
  const { day, coins } = status;
  const credited = addCoins(save, coins);
  if (credited === save || !Number.isSafeInteger(claims)) return { kind: 'refused', save, status };

  return {
    kind: 'paid', day, coins,
    save: { ...credited, daily: { ...save.daily, lastDay: today, streakDay: day, claims } },
  };
}

export function claim(save: Save, today: string): DailyClaim {
  const status = statusFor(save.daily, today);
  return status.kind === 'ready' ? pay(save, today, status) : { kind: 'refused', save, status };
}

type ClaimNet = Pick<Net, 'claimDaily'>;
export type DailySleep = (milliseconds: number) => Promise<void>;

const CLAIM_TIMEOUT_MS = 3000;
const offline = { kind: 'offline' } as const;

async function askDaily(net: ClaimNet, sleep?: DailySleep): Promise<DailyNetResult> {
  let timer: ReturnType<typeof setTimeout> | undefined;
  try {
    const request = net.claimDaily().catch(() => offline);
    const waiting = sleep ? sleep(CLAIM_TIMEOUT_MS) : new Promise<void>(resolve => {
      timer = setTimeout(resolve, CLAIM_TIMEOUT_MS);
    });
    return await Promise.race([request, waiting.then(() => offline)]);
  } catch {
    return offline;
  } finally {
    if (timer !== undefined) clearTimeout(timer);
  }
}

function clearUnsent(save: Save): Save {
  return save.daily.unsentDay === null ? save : { ...save, daily: { ...save.daily, unsentDay: null } };
}

export async function claimToday(save: Save, today: string, net: ClaimNet, sleep?: DailySleep): Promise<DailyClaim> {
  const status = statusFor(save.daily, today);
  if (status.kind !== 'ready') return { kind: 'refused', save, status };

  const answer = await askDaily(net, sleep);
  if (answer.kind === 'offline') {
    const result = claim(save, today);
    return result.kind === 'paid'
      ? { ...result, save: { ...result.save, daily: { ...result.save.daily, unsentDay: today } } }
      : result;
  }
  const cleared = clearUnsent(save);
  if (answer.kind === 'already') {
    const reconciled = { ...cleared, daily: { ...cleared.daily, lastDay: today } };
    return { kind: 'refused', save: reconciled, status: statusFor(reconciled.daily, today) };
  }
  if (answer.kind === 'paid') {
    const day = DAILY_COINS.indexOf(answer.coins) + 1;
    if (day > 0) return pay(cleared, today, { kind: 'ready', day, coins: answer.coins });
  }
  return { kind: 'refused', save: cleared, status };
}

export async function syncDaily(save: Save, today: string, net: ClaimNet, sleep?: DailySleep): Promise<Save> {
  const { unsentDay } = save.daily;
  if (unsentDay === null || unsentDay > today) return save;
  if (unsentDay < today) return clearUnsent(save);
  const answer = await askDaily(net, sleep);
  return answer.kind === 'offline' ? save : clearUnsent(save);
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
