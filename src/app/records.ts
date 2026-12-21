import { MISSIONS } from '../core/data/missions.ts';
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
