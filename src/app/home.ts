import shop from '../../design/shop.json' with { type: 'json' };
import type { SoldierLook } from '../render/draw.ts';
import { drawScreen, type ScreenDrawOptions } from './drawScreen.ts';
import { SCREENS } from './screens.ts';
import type { Controller } from './router.ts';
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

export function uniformLook(id: string): SoldierLook {
  const uniform = shop.uniforms.find(item => item.id === id) ?? shop.uniforms[0];
  if (!uniform) throw new Error('Missing uniforms in design/shop.json');
  return { body: `#${uniform.body}`, dark: `#${uniform.dark}` };
}

export function faceAt(seconds: number): number {
  const period = 8;
  const elapsed = ((seconds % period) + period) % period;
  return elapsed * (2 * Math.PI / period);
}

export const RESULT_EXIT = 'home';

type HomeOptions = {
  getSave(): Save;
  today(): string;
  t(key: string): string;
  getPressed(nowMs: number): ScreenDrawOptions['pressed'];
};

const homeLayout = SCREENS.find(screen => screen.id === 'home')!;

export function createHomeController(options: HomeOptions) {
  function read() {
    return homeView(options.getSave(), options.today());
  }
  let view = read();
  return {
    enter() { view = read(); },
    leave() {},
    get view() { return view; },
    action(_content: string) { return { kind: 'stay' } as const; },
    draw(c, now) {
      const pressed = options.getPressed(now);
      drawScreen(c, homeLayout, options.t, {
        values: {
          coins: { caption: String(view.coins), fraction: 0 },
          stars: { caption: String(view.stars) + ' / ' + view.maxStars, fraction: view.stars / view.maxStars },
        },
        ...(pressed && { pressed }),
      });
    },
  } satisfies Controller & { readonly view: HomeView };
}
