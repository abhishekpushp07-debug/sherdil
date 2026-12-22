import { ENEMY_KINDS } from '../core/data/enemies.ts';
import { ENDLESS, MISSIONS } from '../core/data/missions.ts';
import type { Board } from '../platform/net.ts';
import { boardFor } from './boards.ts';
import { totalStars, unlocked, wonIds } from './progress.ts';
import type { Save } from './save.ts';

export function campaignRecords(save: Pick<Save, 'stars' | 'best'>) {
  const won = new Set(wonIds(save));
  const chapters = ([1, 2] as const).map((part) => {
    const missions = MISSIONS.filter((mission) => mission.part === part).map(({ id }) => {
      const best = save.best[id];
      return {
        id,
        stars: save.stars[id] ?? 0,
        unlocked: unlocked(save, id),
        bestSeconds: best?.seconds || null,
        bestKills: best?.kills ?? null,
      };
    });
    return {
      part,
      missions,
      stars: missions.reduce((total, mission) => total + mission.stars, 0),
      maxStars: missions.length * 3,
      missionsWon: missions.filter(({ id }) => won.has(id)).length,
      missionCount: missions.length,
    };
  });
  return {
    stars: totalStars(save),
    maxStars: MISSIONS.length * 3,
    missionsWon: won.size,
    missionCount: MISSIONS.length,
    chapters,
  };
}

export function lifetimeRecords({ totals: { runs, wins, kills, seconds } }: Pick<Save, 'totals'>) {
  if (runs === 0) return { runs, wins, kills, seconds: null, winPercent: null };
  return { runs, wins, kills, seconds, winPercent: Math.round((wins / runs) * 100) };
}

export function formatPlayTime(seconds: number | null): string | null {
  if (seconds === null) return null;
  const elapsed = Math.floor(seconds);
  const hours = Math.floor(elapsed / 3600);
  const minutes = Math.floor((elapsed % 3600) / 60);
  const remainder = String(elapsed % 60).padStart(2, '0');
  return hours > 0 ? `${hours}:${String(minutes).padStart(2, '0')}:${remainder}` : `${minutes}:${remainder}`;
}

export function killBreakdown({ totals: { byKind } }: Pick<Save, 'totals'>) {
  return ENEMY_KINDS.map((kind) => ({ kind, kills: byKind[kind] }));
}

type EndlessRecord = { unlocked: false; bestSeconds: null } | { unlocked: true; bestSeconds: number | null };

export function endlessRecords(save: Pick<Save, 'stars' | 'endlessBest'>): EndlessRecord {
  if (!unlocked(save, ENDLESS.id)) return { unlocked: false, bestSeconds: null };
  return { unlocked: true, bestSeconds: save.endlessBest || null };
}

export const BOARD_TABS = ['time', 'kills', 'endless', 'stars'] as const;
export type BoardTab = typeof BOARD_TABS[number];
export type BoardChoice = number | 'week' | 'all';

export const BOARD_CHOICES: Readonly<Record<BoardTab, readonly BoardChoice[]>> = {
  time: MISSIONS.filter(m => boardFor(m) === 'time').map(m => m.id),
  kills: MISSIONS.filter(m => boardFor(m) === 'kills').map(m => m.id),
  endless: ['week', 'all'],
  stars: [0],
};

export function boardQuery(tab: BoardTab, choice: BoardChoice, today: string) {
  const board: Board = tab === 'endless' && choice === 'week' ? 'endless_week' : tab;
  const mission = tab === 'stars' ? 0 : tab === 'endless' ? ENDLESS.id : Number(choice);
  let week = '1970-01-05';
  if (board === 'endless_week') {
    // today is already an IST day. UTC calendar arithmetic avoids applying
    // the device's time zone or daylight-saving transitions a second time.
    const monday = new Date(today + 'T00:00:00Z');
    monday.setUTCDate(monday.getUTCDate() - (monday.getUTCDay() + 6) % 7);
    week = monday.toISOString().slice(0, 10);
  }
  return { board, mission, week };
}

export function formatBoardTime(seconds: number | string): string {
  const tenths = Math.round(Number(seconds) * 10);
  if (!Number.isSafeInteger(tenths) || tenths < 0) return '–';
  const sec = String(Math.floor(tenths % 600 / 10)).padStart(2, '0');
  return `${Math.floor(tenths / 600)}:${sec}.${tenths % 10}`;
}

export function formatKills(value: number | string): string {
  const count = Number(value);
  if (!Number.isSafeInteger(count) || count < 0) return '–';
  let text = String(count);
  for (let i = text.length - 3; i > 0; i -= 2) text = text.slice(0, i) + ',' + text.slice(i);
  return text;
}

export function formatValue(tab: BoardTab, value: number | string): string {
  if (tab === 'kills') return formatKills(value);
  if (tab === 'stars') return `${Number(value)}/${MISSIONS.length * 3}`;
  return formatBoardTime(value);
}
