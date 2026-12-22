import { ENEMY_KINDS } from '../core/data/enemies.ts';
import { ENDLESS, MISSIONS } from '../core/data/missions.ts';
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
