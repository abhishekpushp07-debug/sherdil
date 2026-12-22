import { disc, text } from '../render/primitives.ts';
import { clamp } from '../core/geom.ts';
import { homeBar, homeButton } from '../render/home.ts';
import { numberText } from './format.ts';
import shop from '../../design/shop.json' with { type: 'json' };
import { type Ctx, drawSoldier, type SoldierLook } from '../render/draw.ts';
import type { ScreenDrawOptions } from './drawScreen.ts';
import { pressScale, SCREENS } from './screens.ts';
import type { Command, Controller } from './router.ts';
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

export function homeBars(save: Pick<Save, 'coins'>): { coinText: string } {
  return { coinText: numberText(save.coins) };
}

export function starBar(stars: number): { text: string; fill: number } {
  const total = Number.isFinite(stars) ? stars : 0;
  return { text: `${numberText(total)} / ${MAX_STARS}`, fill: clamp(total / MAX_STARS, 0, 1) };
}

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

export type HomePress =
  | { readonly kind: 'stay' }
  | { readonly kind: 'push'; readonly id: HomeAction }
  | { readonly kind: 'locked'; readonly line: 'home.endless.locked'; readonly sound: 'locked' };

export function homePress(action: HomeAction | null, view: Pick<HomeView, 'endlessOpen'>): HomePress {
  if (action === null) return { kind: 'stay' };
  if (action === 'endless' && !view.endlessOpen) {
    return { kind: 'locked', line: 'home.endless.locked', sound: 'locked' };
  }
  return { kind: 'push', id: action };
}

export const RESULT_EXIT = 'home';

type HomeOptions = {
  portrait(c: Ctx, seconds: number, angle: number, look: SoldierLook): boolean;
  reduced(): boolean;
  dismiss(): void;
  getSave(): Save;
  update(save: Save): void;
  sound?(key: string): void;
  today(): string;
  t(key: string): string;
  getPressed(nowMs: number): ScreenDrawOptions['pressed'];
};

const homeLayout = SCREENS.find(screen => screen.id === 'home')!;

const body = { ...homeLayout, elements: homeLayout.elements.filter(e => e.kind !== 'panel') };
const panel = homeLayout.elements.find(e => e.kind === 'panel')!;

export function createHomeController(options: HomeOptions) {
  function read() {
    return homeView(options.getSave(), options.today());
  }
  let view = read();
  let started: number | undefined;
  return {
    enter() { view = read(); started = undefined; },
    leave() { options.dismiss(); },
    get view() { return view; },
    action(content: string): Command {
      const id = actionFor(content);
      if (id === 'medals') {
        const current = options.getSave();
        const marked = markMedalsSeen(current);
        if (marked !== current) options.update(marked);
      }
      const result = homePress(id, view);
      if (result.kind !== 'locked') return result;
      options.sound?.(result.sound);
      return { kind: 'stay' };
    },
    draw(c, now) {
      started ??= now;
      const seconds = options.reduced() ? 0 : (now - started) / 1000;
      const angle = faceAt(seconds);
      const look = uniformLook(options.getSave().wearing.uniform);
      if (!options.portrait(c, seconds, angle, look)) {
        c.save();
        c.translate(panel.x + panel.w / 2, panel.y + panel.h / 2);
        c.scale(6, 6);
        drawSoldier(c, 0, 0, angle, null, false, look);
        c.restore();
      }
      const pressed = options.getPressed(now);
      if (pressed?.content === 'menu.endless' && !view.endlessOpen) {
        text(c, options.t('home.endless.locked'), 472, 1165, 27, '#ffd284', 'center', true);
      }
      for (const item of body.elements) {
        const key = item.content;
        if (key === 'coins') homeBar(c, item, key, homeBars(view).coinText, 0);
        if (key === 'stars') {
          const stars = starBar(view.stars);
          homeBar(c, item, key, stars.text, stars.fill);
        }
        if (item.kind === 'button') {
          const scale = pressed?.content === key ? pressScale(pressed.elapsedMs) : 1;
          homeButton(c, item, key, options.t(key), key === 'menu.endless' && !view.endlessOpen, scale);
          const count = key === 'menu.medals' ? view.medalBadge : 0;
          if (count || (key === 'menu.daily' && view.dailyBadge)) {
            const x = item.x + item.w - 5, y = item.y + 6, r = count ? 19 : 10;
            disc(c, x, y, r + 2, '#ffdf9a');
            disc(c, x, y, r, '#b53e20');
            if (count) text(c, count > 9 ? '9+' : String(count), x, y + 1, 22, '#ffffff', 'center', true);
          }
        }
      }
    },
  } satisfies Controller & { readonly view: HomeView };
}
