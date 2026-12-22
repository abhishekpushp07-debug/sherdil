import type { Save } from './save.ts';

export type HomeView = {
  readonly coins: number;
  readonly stars: number;
  readonly maxStars: number;
  readonly endlessOpen: boolean;
};

const CAMPAIGN_MISSIONS = 20;
const MAX_STARS = CAMPAIGN_MISSIONS * 3;

export function homeView(save: Save, _today: string): HomeView {
  let stars = 0;
  for (let mission = 1; mission <= CAMPAIGN_MISSIONS; mission++) stars += save.stars[mission] ?? 0;
  return { coins: save.coins, stars, maxStars: MAX_STARS, endlessOpen: (save.stars[10] ?? 0) > 0 };
}
