import type { PagePointer } from '../platform/page.ts';
import links from '../../design/links.json' with { type: 'json' };
import { VIEW } from '../core/data/arsenal.ts';
import { LANG_NAMES, type Lang } from '../core/data/strings.ts';
import type { Comfort } from '../render/comfort.ts';
import { openLink } from '../platform/link.ts';
import { setBlood, type Fx } from '../render/fx.ts';
import { box, type Ctx } from '../render/primitives.ts';
import { settingsBackdrop, settingsRow } from '../render/settings.ts';
import { drawScreen, type ScreenDrawOptions } from './drawScreen.ts';
import type { Command, Controller } from './router.ts';
import { newSave, type Save } from './save.ts';
import { hitTest, pressScale, SCREENS, type ScreenDef } from './screens.ts';

export type SettingsAction = 'sound' | 'music' | 'vibrate' | 'blood' | 'shake' | 'lang' | 'privacy' | 'credits' | 'comfort' | 'back' | 'reset';

export function actionFor(content: string): SettingsAction | null {
  switch (content) {
    case 'settings.sound': return 'sound';
    case 'settings.music': return 'music';
    case 'settings.vibrate': return 'vibrate';
    case 'settings.blood': return 'blood';
    case 'settings.shake': return 'shake';
    case 'settings.lang': return 'lang';
    case 'settings.privacy': return 'privacy';
    case 'settings.credits': return 'credits';
    case 'settings.comfort': return 'comfort';
    case 'menu.back': return 'back';
    case 'settings.reset': return 'reset';
    default: return null;
  }
}

export function rowLabel(action: SettingsAction, save: Save, t: (key: string) => string): string {
  if (action === 'back') return t('menu.back');
  const name = t(`settings.${action}`);
  switch (action) {
    case 'privacy': case 'credits': case 'comfort': case 'reset': return name;
    case 'lang': return `${name}: ${LANG_NAMES[save.lang]}`;
    default: return `${name}: ${t(save[action] ? 'settings.on' : 'settings.off')}`;
  }
}

export function toggle(save: Save, action: SettingsAction): Save {
  switch (action) {
    case 'sound':
    case 'music':
    case 'vibrate':
    case 'blood':
    case 'shake': return { ...save, [action]: !save[action] };
    case 'lang': return { ...save, lang: ((save.lang + 1) % LANG_NAMES.length) as Lang };
    default: return save;
  }
}

const nextHold = { short: 'normal', normal: 'long', long: 'short' } as const;
type ComfortRow = keyof Comfort;

export function toggleComfort(save: Save, row: ComfortRow): Save {
  const comfort = { ...save.comfort };
  switch (row) {
    case 'holdSkip': comfort.holdSkip = nextHold[comfort.holdSkip]; break;
    case 'numbers': comfort.numbers = comfort.numbers === 'latin' ? 'hindi' : 'latin'; break;
    default: comfort[row] = !comfort[row];
  }
  return { ...save, comfort };
}

export type SettingsHooks = {
  setSound?(on: boolean): void;
  setVibrate?(on: boolean): void;
  setBlood?(on: boolean): void;
  setShake?(on: boolean): void;
  setLang?(lang: Lang): void;
  buzz?(): void;
};

export function applySettings(before: Save | null, save: Save, hooks: SettingsHooks): void {
  if (before?.sound !== save.sound) hooks.setSound?.(save.sound);
  if (before?.vibrate !== save.vibrate) hooks.setVibrate?.(save.vibrate);
  if (before?.blood !== save.blood) hooks.setBlood?.(save.blood);
  if (before?.shake !== save.shake) hooks.setShake?.(save.shake);
  if (before?.lang !== save.lang) hooks.setLang?.(save.lang);
  if (before?.vibrate === false && save.vibrate) hooks.buzz?.();
}

export function applyBlood(fx: Fx, on: boolean): void {
  setBlood(fx, on);
}

export function applyShake(fx: Fx, on: boolean): void {
  fx.shakeOn = on;
  if (!on) fx.shake = 0;
}

export function infoLine(version: string, playerId: string | null, t: (key: string) => string): string {
  const player = playerId ? `${t('settings.player')} ${playerId.slice(0, 8)}` : t('settings.guest');
  return `${t('settings.version')} ${version} · ${player}`;
}

type SettingsOptions = {
  getSave(): Save;
  t(key: string): string;
  changeSave?(save: Save): void;
  hooks?: SettingsHooks;
  version?: string;
  campaign?: HTMLImageElement;
  onAction?(action: Exclude<SettingsAction, 'back' | 'reset'>): Command | void;
  getPressed?(nowMs: number): ScreenDrawOptions['pressed'];
};

const palette = {
  text: '#fff4de', button: '#172e3b', buttonEdge: '#c09961', row: '#172f40', rowEdge: '#456074',
};

export function createSettingsController({
  getSave, t, changeSave, hooks = {}, onAction, getPressed, version, campaign,
}: SettingsOptions): Controller {
  const screen = SCREENS.find(({ id }) => id === 'settings');
  if (!screen) throw new Error('Missing settings screen in design/screens.json');
  const rows = screen.elements.filter(({ kind }) => kind === 'list');
  const notice = { kind: 'text', content: 'settings.privacy.soon', x: 60, y: 959, w: 600, h: 54 } as const;
  const withNotice: ScreenDef = {
    ...screen,
    elements: [...screen.elements, notice],
  };
  let showPrivacyNotice = false;

  return {
    enter() { showPrivacyNotice = false; },
    leave() {},
    action(content) {
      const action = actionFor(content);
      if (action === 'back') return { kind: 'pop' };
      if (action === 'credits' || action === 'comfort') return { kind: 'push', id: action };
      if (action === 'privacy') {
        showPrivacyNotice = !openLink(links.privacy);
        return { kind: 'stay' };
      }
      if (!action || action === 'reset') return { kind: 'stay' };
      if (changeSave) {
        const before = getSave();
        const save = toggle(before, action);
        if (save !== before) {
          changeSave(save);
          applySettings(before, save, hooks);
          return { kind: 'stay' };
        }
      }
      return onAction?.(action) ?? { kind: 'stay' };
    },
    draw(c, nowMs) {
      settingsBackdrop(c, campaign, showPrivacyNotice ? notice : undefined);

      const save = getSave();
      const label = (content: string) => {
        const action = actionFor(content);
        if (action) return rowLabel(action, save, t);
        if (content === 'value:info') return version ? infoLine(version, save.playerId, t) : '';
        return t(content);
      };
      const pressed = getPressed?.(nowMs);
      for (const row of rows) {
        const action = actionFor(row.content);
        if (action === 'sound' || action === 'music' || action === 'blood' || action === 'shake' || action === 'vibrate' || action === 'lang') {
          const scale = pressed?.content === row.content ? pressScale(pressed.elapsedMs) : 1;
          settingsRow(c, row, action, rowLabel(action, save, t), action !== 'lang' && save[action], scale);
        }
      }
      drawScreen(c, showPrivacyNotice ? withNotice : screen, label,
        { palette, heading: 'menu.settings', ...(pressed && { pressed }) });
    },
  };
}

const comfortRows = new Map<string, ComfortRow>([
  ['comfort.lessShake', 'lessShake'], ['comfort.bigText', 'bigText'], ['comfort.leftPause', 'leftPause'],
  ['comfort.holdSkip', 'holdSkip'], ['comfort.numbers', 'numbers'],
]);

type ComfortOptions = Pick<SettingsOptions, 'getSave' | 't' | 'campaign' | 'getPressed'> & {
  changeSave(save: Save): void;
};

export function createComfortController({ getSave, t, changeSave, campaign, getPressed }: ComfortOptions): Controller {
  const screen = SCREENS.find(({ id }) => id === 'comfort');
  if (!screen) throw new Error('Missing comfort screen in design/screens.json');
  return {
    enter() {},
    leave() {},
    action(content) {
      if (content === 'menu.back') return { kind: 'pop' };
      const row = comfortRows.get(content);
      if (row) changeSave(toggleComfort(getSave(), row));
      return { kind: 'stay' };
    },
    draw(c, nowMs) {
      settingsBackdrop(c, campaign);
      const { comfort } = getSave();
      const lists: Record<string, { columns: number; rows: string[] }> = {};
      for (const [content, row] of comfortRows) {
        const value = comfort[row];
        const label = typeof value === 'boolean' ? t(value ? 'settings.on' : 'settings.off') : t(`comfort.${value}`);
        lists[content] = { columns: 1, rows: [`${t(content)} · ${label}`] };
      }
      const pressed = getPressed?.(nowMs);
      drawScreen(c, screen, t, { lists, palette, heading: 'settings.comfort', ...(pressed && { pressed }) });
    },
  };
}

export type ResetHold = Readonly<{ startedMs: number; fired: boolean }> | null;
type HoldResult = { hold: ResetHold; fraction: number; fired: boolean };

export function start(nowMs: number, current: ResetHold = null): ResetHold {
  if (current || !Number.isFinite(nowMs) || nowMs < 0) return current;
  return { startedMs: nowMs, fired: false };
}

export function tick(hold: ResetHold, nowMs: number, inside = true): HoldResult {
  if (!hold || !inside || !Number.isFinite(nowMs) || nowMs < hold.startedMs) {
    return { hold: null, fraction: 0, fired: false };
  }
  if (hold.fired) return { hold, fraction: 1, fired: false };
  const fraction = Math.min(1, (nowMs - hold.startedMs) / 3000);
  const fired = fraction === 1;
  return { hold: fired ? { ...hold, fired } : hold, fraction, fired };
}

// The release can be the first sample at the threshold, between animation frames.
export function release(hold: ResetHold, nowMs: number, inside = true): HoldResult {
  return { hold: null, fraction: 0, fired: tick(hold, nowMs, inside).fired };
}

export function resetProgress(save: Save, nowIso: string): Save {
  const { lang, blood, sound, music, vibrate, shake, playerId, birthYear, adsPersonal, cloudVersion } = save;
  return { ...newSave(nowIso), lang, blood, sound, music, vibrate, shake, playerId, birthYear, adsPersonal, cloudVersion };
}

const confirmation: ScreenDef = {
  id: 'confirm', title: 'settings.reset.ask', how: '',
  elements: [
    { kind: 'text', content: 'settings.reset.ask', x: 82, y: 495, w: 556, h: 135 },
    { kind: 'button', content: 'menu.no', x: 90, y: 670, w: 252, h: 100 },
    { kind: 'button', content: 'menu.yes', x: 378, y: 670, w: 252, h: 100 },
  ],
};

export function createResetGuard(confirm: () => void) {
  const settings = SCREENS.find(s => s.id === 'settings')!;
  const button = settings.elements.find(e => e.content === 'settings.reset')!;
  let owner: number | null = null;
  let hold: ResetHold = null;
  let fraction = 0;
  let asking = false;

  function cancel(): void {
    owner = null;
    hold = null;
    fraction = 0;
    asking = false;
  }

  function advance(result: HoldResult): void {
    hold = result.hold;
    fraction = result.fraction;
    if (result.fired) asking = true;
    if (!hold) owner = null;
  }

  return {
    get asking() { return asking; },
    get active() { return !!hold && !asking; },
    cancel,
    back(): Command {
      if (!asking && !hold) return { kind: 'pop' };
      cancel();
      return { kind: 'stay' };
    },
    step(now: number) {
      if (hold && !asking) advance(tick(hold, now));
    },
    input(event: PagePointer, now: number): boolean {
      const { kind, id, x, y } = event;
      if (owner !== null) {
        if (id !== owner) return true;
        if (kind === 'cancel') cancel();
        else if (kind === 'up') advance(release(hold, now, hitTest(settings, x, y) === 'settings.reset'));
        else if (!asking) advance(tick(hold, now, hitTest(settings, x, y) === 'settings.reset'));
        return true;
      }
      if (asking) {
        const answer = kind === 'down' && hitTest(confirmation, x, y);
        if (answer === 'menu.no' || answer === 'menu.yes') {
          cancel();
          if (answer === 'menu.yes') confirm();
        }
        return true;
      }
      if (kind !== 'down' || hitTest(settings, x, y) !== 'settings.reset') return false;
      hold = start(now);
      if (hold) owner = id;
      return true;
    },
    draw(c: Ctx, t: (key: string) => string) {
      if (asking) {
        box(c, 0, 0, VIEW.w, VIEW.h, '#060e0ce0');
        box(c, 48, 458, 624, 358, '#182720', '#b29869', 22);
        drawScreen(c, confirmation, t, { palette });
      } else if (hold && fraction > 0) {
        box(c, button.x + 6, button.y + button.h - 8, (button.w - 12) * fraction, 5, '#f3c36e');
      }
    },
  };
}
