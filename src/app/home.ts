import type { Save } from './save.ts';

export type HomeView = {
  readonly coins: number;
  readonly stars: number;
  readonly maxStars: number;
  readonly endlessOpen: boolean;
  readonly dailyBadge: boolean;
  readonly medalBadge: number;
};

const CAMPAIGN_MISSIONS = 20;
const MAX_STARS = CAMPAIGN_MISSIONS * 3;

function unseenMedalMarks(save: Save): string[] {
  const seen = new Set(save.seen);
  return Object.keys(save.medals).map(id => `medal:${id}`).filter(mark => !seen.has(mark));
}

export function homeView(save: Save, today: string): HomeView {
  let stars = 0;
  for (let mission = 1; mission <= CAMPAIGN_MISSIONS; mission++) stars += save.stars[mission] ?? 0;
  const { lastDay } = save.daily;
  return {
    coins: save.coins,
    stars,
    maxStars: MAX_STARS,
    endlessOpen: (save.stars[10] ?? 0) > 0,
    dailyBadge: lastDay === null || lastDay < today,
    medalBadge: unseenMedalMarks(save).length,
  };
}

export function markMedalsSeen(save: Save): Save {
  const marks = unseenMedalMarks(save);
  return marks.length === 0 ? save : { ...save, seen: [...save.seen, ...marks] };
}

export type HomeAction = 'missions' | 'endless' | 'shop' | 'medals' | 'records' | 'daily' | 'settings';

export function actionFor(content: string): HomeAction | null {
  switch (content) {
    case 'menu.missions': return 'missions';
    case 'menu.endless': return 'endless';
    case 'menu.shop': return 'shop';
    case 'menu.medals': return 'medals';
    case 'menu.records': return 'records';
    case 'menu.daily': return 'daily';
    case 'menu.settings': return 'settings';
    default: return null;
  }
}
