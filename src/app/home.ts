import type { PagePointer } from '../platform/page.ts';
import { sentryControl } from './sentry.ts';
import { statusFor } from './daily.ts';
import { lookFor } from '../render/look.ts';
import { formatCoins } from './economy.ts';
import { endlessOpen } from './progress.ts';
import { box, disc, text } from '../render/primitives.ts';
import { clamp } from '../core/geom.ts';
import { inspectionMark } from '../render/inspect.ts';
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
  return { coinText: formatCoins(save.coins) };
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
  return {
    coins: save.coins,
    stars,
    maxStars: MAX_STARS,
    endlessOpen: endlessOpen(save),
    dailyBadge: statusFor(save.daily, today).kind === 'ready',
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

export function homePress(action: HomeAction | null, view: Pick<HomeView, 'endlessOpen'>, askingLeave = false): HomePress {
  if (askingLeave || action === null) return { kind: 'stay' };
  if (action === 'endless' && !view.endlessOpen) {
    return { kind: 'locked', line: 'home.endless.locked', sound: 'locked' };
  }
  return { kind: 'push', id: action };
}

export const HOME_LEAVE_ASK = 'home.leave.ask';

export function homeBack(askingLeave: boolean, reply: 'back' | 'no' = 'back'): boolean {
  return reply === 'back' && !askingLeave;
}

export function homeLeave(askingLeave: boolean, yes: boolean, hooks: { flush(): void; exit(): void }): false {
  if (askingLeave && yes) {
    hooks.flush();
    hooks.exit();
  }
  return false;
}

export const RESULT_EXIT = 'home';

type HomeOptions = {
  portrait(c: Ctx, seconds: number, angle: number, look: SoldierLook, zoom: number): boolean;
  live?(): boolean;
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
  let look = lookFor(options.getSave().wearing);
  let started: number | undefined;
  let asking = false;
  let turn = sentryControl(), spin = 0;
  const enabled = () => !asking && !!options.live?.();
  const inspect = {
    pointer: (e: PagePointer, now: number) => enabled() && turn.pointer(e,now,spin,options.reduced()),
    key: (k: string, now: number) => enabled() && turn.key(k,now,spin,options.reduced()),
    back: (now: number) => enabled() && turn.back(now,spin,options.reduced()),
    cancel: () => turn.cancel(),
  };
  return {
    inspect,
    enter() { turn = sentryControl(); spin = 0; view = read(); look = lookFor(options.getSave().wearing); started = undefined; },
    leave() { turn.cancel(); options.dismiss(); },
    get view() { return view; },
    get asking() { return asking; },
    ask(show: boolean) { turn.cancel(); asking = show; },
    action(content: string): Command {
      if (asking) return { kind: 'stay' };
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
      spin = faceAt(seconds);
      const {angle,zoom} = turn.read(now,spin,options.reduced());
      if (!options.portrait(c, seconds, angle, look, zoom)) {
        c.save();
        c.translate(panel.x + panel.w / 2, panel.y + panel.h / 2);
        c.scale(6, 6);
        drawSoldier(c, 0, 0, angle, null, false, look);
        c.restore();
      }
      if (enabled()) inspectionMark(c,turn.close,zoom);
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
      if (asking) {
        box(c, 0, 0, 720, 1280, '#04101bcc');
        box(c, 46, 478, 628, 304, '#102938', '#9f8357', 18);
        text(c, options.t(HOME_LEAVE_ASK), 360, 565, 38, '#fff5df', 'center', true);
        for (const choice of answers) {
          box(c, choice.x, choice.y, choice.w, choice.h, choice.yes ? '#3b515c' : '#ffc265', undefined, 12);
          text(c, options.t(choice.yes ? 'menu.yes' : 'menu.no'), choice.x + choice.w / 2,
            choice.y + choice.h / 2, 32, choice.yes ? '#fff5df' : '#112436', 'center', true);
        }
      }
    },
  } satisfies Controller & { inspect: typeof inspect; readonly view: HomeView; readonly asking: boolean; ask(show: boolean): void };
}

const answers = [
  { x: 80, y: 636, w: 264, h: 104, yes: false },
  { x: 376, y: 636, w: 264, h: 104, yes: true },
];

export function homeReply(x: number, y: number): boolean | undefined {
  return answers.find(a => x >= a.x && x <= a.x + a.w && y >= a.y && y <= a.y + a.h)?.yes;
}
