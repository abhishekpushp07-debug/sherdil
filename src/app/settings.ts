import { LANG_NAMES } from '../core/data/strings.ts';
import type { Save } from './save.ts';

export type SettingsAction = 'sound' | 'music' | 'vibrate' | 'blood' | 'lang' | 'privacy' | 'credits' | 'back';

export function actionFor(content: string): SettingsAction | null {
  switch (content) {
    case 'settings.sound': return 'sound';
    case 'settings.music': return 'music';
    case 'settings.vibrate': return 'vibrate';
    case 'settings.blood': return 'blood';
    case 'settings.lang': return 'lang';
    case 'settings.privacy': return 'privacy';
    case 'settings.credits': return 'credits';
    case 'menu.back': return 'back';
    default: return null;
  }
}

export function rowLabel(action: SettingsAction, save: Save, t: (key: string) => string): string {
  if (action === 'back') return t('menu.back');
  const name = t(`settings.${action}`);
  switch (action) {
    case 'privacy': case 'credits': return name;
    case 'lang': return `${name}: ${LANG_NAMES[save.lang]}`;
    default: return `${name}: ${t(save[action] ? 'settings.on' : 'settings.off')}`;
  }
}
