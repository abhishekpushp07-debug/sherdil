import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createI18n } from '../../src/app/i18n.ts';
import { newSave } from '../../src/app/save.ts';
import { SCREENS } from '../../src/app/screens.ts';
import { actionFor, rowLabel } from '../../src/app/settings.ts';
import { STRINGS } from '../../src/core/data/strings.ts';

test('settings strings: three languages', () => {
  const keys = [
    'settings.on', 'settings.off', 'settings.credits', 'settings.reset', 'settings.reset.ask',
    'menu.yes', 'menu.no', 'settings.version', 'settings.player', 'settings.guest', 'settings.privacy.soon',
    'credits.respect',
  ];
  for (const key of keys) {
    const row = STRINGS[key];
    assert.equal(row?.length, 3, key);
    assert.ok(row?.every(line => line.trim().length > 0), key);
  }
});

test('settings actions: every row', () => {
  const screen = SCREENS.find(({ id }) => id === 'settings');
  assert.ok(screen);
  const tappable = screen.elements.filter(({ kind }) => kind === 'list' || kind === 'button');
  assert.deepEqual(tappable.map(({ content }) => actionFor(content)),
    ['sound', 'music', 'vibrate', 'blood', 'lang', 'privacy', 'credits', 'back']);
  assert.ok(tappable.some(({ content }) => content === 'settings.credits'));
  assert.equal(actionFor('value:info'), null);
});

test('settings label: state', () => {
  const save = { ...newSave(), sound: false, music: false, vibrate: false, blood: false, lang: 1 } as const;
  const { t } = createI18n(STRINGS, 2);
  assert.equal(rowLabel('sound', save, t), 'Sound: Off');
  assert.equal(rowLabel('music', save, t), 'Music: Off');
  assert.equal(rowLabel('vibrate', save, t), 'Vibration: Off');
  assert.equal(rowLabel('blood', save, t), 'Show blood: Off');
  assert.equal(rowLabel('lang', save, t), 'Language: हिन्दी');
});
