import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createI18n } from '../../src/app/i18n.ts';
import { STRINGS } from '../../src/core/data/strings.ts';

test('i18n: t uses the current language', () => {
  const i18n = createI18n(STRINGS, 0);
  assert.equal(i18n.lang, 0);
  assert.equal(i18n.t('menu.play'), 'Khelo');

  i18n.setLang(1);
  assert.equal(i18n.lang, 1);
  assert.equal(i18n.t('menu.play'), 'खेलो');

  i18n.setLang(2);
  assert.equal(i18n.lang, 2);
  assert.equal(i18n.t('menu.play'), 'Play');
});

test('i18n: falls back to English', () => {
  const translated = createI18n({ 'menu.play': ['Khelo', '', 'Play'] }, 1);
  assert.equal(translated.t('menu.play'), 'Play');

  const missing = createI18n({ 'menu.play': ['Khelo', '', ''] }, 1);
  assert.equal(missing.t('menu.play'), 'menu.play');
  missing.setLang(2);
  assert.equal(missing.t('menu.play'), 'menu.play');
});

test('i18n: missing key returns key and logs once', () => {
  const reported: string[] = [];
  const table = { 'menu.play': ['Khelo', '', 'Play'] };
  const i18n = createI18n(table, 1, (key) => { reported.push(key); });
  assert.equal(i18n.t('menu.play'), 'Play');
  assert.equal(i18n.t('no.such'), 'no.such');
  i18n.setLang(2);
  assert.equal(i18n.t('no.such'), 'no.such');
  assert.equal(i18n.t('toString'), 'toString');
  assert.deepEqual(reported, ['no.such', 'toString']);
});

test('i18n: every string has three texts', () => {
  const missing = Object.entries(STRINGS)
    .filter(([, row]) => row.length !== 3 || [...row].some((text) => !text?.trim()))
    .map(([key]) => key);
  assert.deepEqual(missing, []);
});

test('i18n: setLang notifies at once', () => {
  const i18n = createI18n(STRINGS, 0);
  const seen: { lang: number; text: string }[] = [];
  const unsubscribe = i18n.onChange((lang) => {
    assert.equal(i18n.lang, lang);
    seen.push({ lang, text: i18n.t('menu.play') });
  });
  i18n.setLang(1);
  assert.deepEqual(seen, [{ lang: 1, text: 'खेलो' }]);
  i18n.setLang(1);
  unsubscribe();

  let removeLater = () => {};
  i18n.onChange(() => { removeLater(); });
  removeLater = i18n.onChange(() => assert.fail('A removed listener ran'));
  i18n.setLang(2);
  assert.deepEqual(seen, [{ lang: 1, text: 'खेलो' }]);
});
