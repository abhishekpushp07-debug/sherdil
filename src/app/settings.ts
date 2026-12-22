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
