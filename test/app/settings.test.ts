import { memoryStorage } from '../../src/platform/storage.ts';
import { createCreditsController } from '../../src/app/credits.ts';
import { dispatch, type RouterState } from '../../src/app/router.ts';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { createI18n } from '../../src/app/i18n.ts';
import { createSaver, decodeSave, loadSave, newSave, writeSave, type Save } from '../../src/app/save.ts';
import { hitTest, SCREENS } from '../../src/app/screens.ts';
import { actionFor, createResetGuard, resetProgress, start, tick, release, applyBlood, applyShake, applySettings, createSettingsController, infoLine, rowLabel } from '../../src/app/settings.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { fxNew, fxStep, PAL, type Ctx } from '../../src/render/draw.ts';

test('settings strings: three languages', () => {
  const keys = [
    'settings.on', 'settings.off', 'settings.shake', 'settings.credits', 'settings.reset', 'settings.reset.ask',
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
    ['sound', 'music', 'vibrate', 'blood', 'shake', 'lang', 'privacy', 'credits', 'comfort', 'back', 'reset']);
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
  assert.equal(rowLabel('shake', save, t), 'Screen shake: On');
  assert.equal(rowLabel('lang', save, t), 'Language: हिन्दी');
});

function checkSwitch(key: 'sound' | 'music' | 'vibrate' | 'blood' | 'shake'): void {
  const initial = newSave();
  let current = initial;
  const writes: Save[] = [];
  const { t } = createI18n(STRINGS, 2);
  const controller = createSettingsController({
    getSave: () => current,
    t,
    changeSave(save: Save) { current = save; writes.push(save); },
  });
  for (let i = 0; i < 2; i++) {
    assert.deepEqual(controller.action(`settings.${key}`), { kind: 'stay' });
  }
  assert.equal(initial[key], true);
  assert.deepEqual(writes, [{ ...initial, [key]: false }, initial]);
  assert.notEqual(writes[1], initial);
}

test('settings saves: sound', () => { checkSwitch('sound'); });
test('settings saves: music', () => { checkSwitch('music'); });
test('settings saves: vibrate', () => { checkSwitch('vibrate'); });
test('settings saves: blood', () => { checkSwitch('blood'); });

test('settings saves: shake', () => { checkSwitch('shake'); });

test('settings shake: stops movement immediately and keeps the hurt glow', () => {
  let save = newSave();
  const fx = fxNew();
  const hooks = { setShake: (on: boolean) => applyShake(fx, on) };
  const controller = createSettingsController({
    getSave: () => save, t: createI18n(STRINGS, 2).t, changeSave(next) { save = next; }, hooks,
  });
  const hit = { type: 'hurt', amount: 8 } as const;
  fxStep(fx, [hit]);
  const glow = fx.hurt;
  assert.ok(fx.shake > 0 && glow > 0);
  controller.action('settings.shake');
  assert.equal(fx.shake, 0);
  assert.equal(fx.hurt, glow);
  assert.equal(save.shake, false);
  fxStep(fx, [hit, { type: 'boom', pos: { x: 40, y: 80 }, r: 120, tag: 'shell' }]);
  assert.equal(fx.shake, 0);
  assert.ok(fx.hurt > 0 && fx.hurt < glow);
  const reloaded = fxNew();
  applySettings(null, save, { setShake: on => applyShake(reloaded, on) });
  assert.equal(reloaded.shakeOn, false);
  controller.action('settings.shake');
  assert.equal(fx.shake, 0);
  fxStep(fx, [hit]);
  assert.ok(fx.shake > 0);
});

test('settings live: sound', () => {
  let save = { ...newSave(), sound: false };
  const calls: string[] = [];
  const hooks = {
    setSound: (on: boolean) => { calls.push(`sound:${on}`); },
    setVibrate: (on: boolean) => { calls.push(`vibrate:${on}`); },
    buzz: () => { calls.push('buzz'); },
  };
  const controller = createSettingsController({
    getSave: () => save,
    t: createI18n(STRINGS, 2).t,
    changeSave(next: Save) { save = next; },
    hooks,
  });
  applySettings(null, save, hooks);
  controller.action('settings.sound');
  controller.action('settings.vibrate');
  controller.action('settings.vibrate');
  controller.action('settings.music');
  assert.deepEqual(calls, ['sound:false', 'vibrate:true', 'sound:true', 'vibrate:false', 'vibrate:true', 'buzz']);
});

test('settings blood: live', () => {
  let save = newSave();
  const fx = fxNew();
  const kill = { type: 'kill', kind: 'sipahi', pos: { x: 20, y: 30 } } as const;
  fxStep(fx, [kill, { ...kill, kind: 'drone' }]);
  const machineSparks = fx.sparks.filter(s => s.life > 0).filter(({ color }) => color !== PAL.blood);
  assert.equal(fx.decals.length, 1);
  assert.ok(fx.sparks.filter(s => s.life > 0).length > machineSparks.length && machineSparks.length > 0);

  const controller = createSettingsController({
    getSave: () => save,
    t: createI18n(STRINGS, 2).t,
    changeSave(next: Save) { save = next; },
    hooks: { setBlood: (on: boolean) => applyBlood(fx, on) },
  });
  controller.action('settings.blood');
  assert.equal(fx.blood, false);
  assert.deepEqual(fx.decals, []);
  assert.deepEqual(fx.sparks.filter(s => s.life > 0), machineSparks);
  fxStep(fx, [kill]);
  assert.deepEqual(fx.decals, []);
  assert.ok(fx.sparks.filter(s => s.life > 0).every(({ color }) => color !== PAL.blood));
});

test('settings saves: language', () => {
  let save = newSave();
  const writes: Save['lang'][] = [];
  const controller = createSettingsController({
    getSave: () => save,
    t: createI18n(STRINGS, 2).t,
    changeSave(next: Save) { save = next; writes.push(next.lang); },
  });
  for (let i = 0; i < 3; i++) controller.action('settings.lang');
  assert.deepEqual(writes, [1, 2, 0]);
  assert.equal(save.lang, 0);
});

test('settings live: language', () => {
  let save = newSave();
  const i18n = createI18n(STRINGS, 2);
  const hooks = { setLang: i18n.setLang };
  const controller = createSettingsController({
    getSave: () => save,
    t: i18n.t,
    changeSave(next: Save) { save = next; },
    hooks,
  });
  const ctx = createCanvas(720, 1280).getContext('2d') as unknown as Ctx;
  const labels: string[] = [];
  ctx.fillText = (label) => { labels.push(label); };
  assert.ok(controller.draw);

  applySettings(null, save, hooks);
  controller.draw(ctx, 0);
  assert.ok(labels.includes('Bhasha: Hinglish'));

  labels.length = 0;
  controller.action('settings.lang');
  controller.draw(ctx, 1);
  assert.ok(labels.includes('भाषा: हिन्दी'));
  assert.ok(labels.includes('आवाज़: चालू'));
  assert.ok(labels.includes('वापस'));
});

test('settings info: line', () => {
  const { t } = createI18n(STRINGS, 2);
  assert.equal(infoLine('1.2.3', null, t), 'Version 1.2.3 · Guest');
  assert.equal(infoLine('1.2.3', 'abcd1234ef567890', t), 'Version 1.2.3 · Player abcd1234');
});

test('settings nav: credits', () => {
  const save = { ...newSave(), coins: 42, sound: false };
  const before = structuredClone(save);
  const { t } = createI18n(STRINGS, save.lang);
  const settings = createSettingsController({
    getSave: () => save, t,
    onAction: action => assert.fail(`Credits should not invoke a settings effect (${action})`),
  });
  const credits = createCreditsController({ t });
  const state: RouterState = { stack: ['settings'], controllers: { settings, credits } };
  const opened = dispatch(state, 'settings.credits');
  assert.deepEqual(opened.stack, ['settings', 'credits']);
  assert.equal(dispatch(opened, 'app.tribute'), opened);
  assert.deepEqual(dispatch(opened, 'menu.back').stack, ['settings']);
  assert.deepEqual(save, before);
});

test('settings reset button: tap', () => {
  const screen = SCREENS.find(({ id }) => id === 'settings')!;
  const button = screen.elements.find(({ content }) => content === 'settings.reset');
  assert.deepEqual(button, { kind: 'button', x: 440, y: 1200, w: 260, h: 60, content: 'settings.reset' });
  const target = hitTest(screen, 570, 1230);
  assert.equal(target, 'settings.reset');
  assert.equal(actionFor(target), 'reset');
  assert.equal(hitTest(screen, 100, 1230), 'menu.back');
  const save = { ...newSave(), coins: 77 };
  const before = structuredClone(save);
  const controller = createSettingsController({
    getSave: () => save, t: key => key, onAction: () => assert.fail('tap must not forward reset'),
  });
  assert.deepEqual(controller.action(target), { kind: 'stay' });
  assert.deepEqual(save, before);
});

test('settings hold: 3 s', () => {
  const held = start(0);
  assert.ok(held);
  assert.deepEqual(tick(held, 0), { hold: held, fraction: 0, fired: false });
  assert.equal(start(1000, held), held, 'another press cannot move the start time');
  const almost = tick(held, 2999);
  assert.equal(almost.fraction, 2999 / 3000);
  assert.equal(almost.fired, false);
  const ready = tick(almost.hold, 3000);
  assert.equal(ready.fraction, 1);
  assert.equal(ready.fired, true);
  assert.equal(held.fired, false, 'tick leaves its input untouched');
  const late = tick(ready.hold, 5000);
  assert.deepEqual(late, { hold: ready.hold, fraction: 1, fired: false });
  const cancelled = { hold: null, fraction: 0, fired: false };
  assert.deepEqual(release(late.hold, 5100), cancelled);
  assert.deepEqual(release(held, 2999), cancelled);
  assert.deepEqual(release(held, 3001, false), cancelled);
  const outside = tick(held, 1000, false);
  assert.deepEqual(outside, cancelled);
  assert.deepEqual(tick(outside.hold, 3100, true), cancelled, 'coming back cannot resume a cancelled hold');
  assert.deepEqual(release(start(500), 3500), { ...cancelled, fired: true }, 'threshold between frames');
  assert.deepEqual(tick(start(500), 499), cancelled);
  assert.deepEqual(tick(held, Infinity), cancelled);
});

test('settings reset: keeps prefs', () => {
  const now = '2025-06-01T11:22:33.000Z';
  const prefs = {
    lang: 2, blood: false, sound: false, music: false, vibrate: false, shake: false,
    playerId: 'test-player', birthYear: 1988, adsPersonal: true, cloudVersion: 9,
  } as const;
  const initial = newSave();
  const full = {
    ...initial, ...prefs, stars: { 1: 3 }, best: { 1: { seconds: 180, kills: 14 } }, endlessBest: 32, coins: 77,
    totals: { runs: 2, wins: 1, seconds: 212, kills: 15, byKind: { ...initial.totals.byKind, sipahi: 15 } },
    owned: {
      uniforms: [...initial.owned.uniforms, 'uniform'], guns: [...initial.owned.guns, 'gun'],
      helmets: [...initial.owned.helmets, 'helmet'],
    },
    wearing: { uniform: 'uniform', gun: 'gun', helmet: 'helmet' },
    medals: { first: '2025-05-30' }, daily: { lastDay: '2025-05-31', streakDay: 2, claims: 2, unsentDay: '2025-05-31' }, seen: ['intro'],
  };
  const before = structuredClone(full);
  const reset = resetProgress(full, now);
  assert.deepEqual(reset, { ...newSave(now), ...prefs });
  assert.deepEqual(decodeSave(JSON.stringify(reset)), { kind: 'ok', save: reset });
  assert.deepEqual(full, before);
  assert.notEqual(reset.owned.uniforms, full.owned.uniforms);
  assert.notEqual(reset.totals.byKind, full.totals.byKind);
});

test('settings confirm: no keeps save', () => {
  let save = { ...newSave(), coins: 77 };
  const guard = createResetGuard(() => { save = resetProgress(save, '2026-01-01T00:00:00Z'); });
  const down = { kind: 'down', x: 580, y: 1230, id: 5 } as const;
  const yes = { ...down, x: 500, y: 722 };
  const no = { ...yes, x: 200 };
  assert.equal(guard.input(down, 0), true);
  guard.step(3000);
  assert.equal(guard.asking, true);
  guard.input({ ...yes, id: 6 }, 3040);
  guard.input({ ...yes, kind: 'up' }, 3100);
  assert.equal(save.coins, 77);
  assert.equal(guard.asking, true);
  guard.input(no, 3200);
  assert.equal(guard.asking, false);
  assert.equal(save.coins, 77);
  guard.input(down, 4000);
  guard.input({ ...down, kind: 'up' }, 7001);
  assert.equal(guard.asking, true);
  guard.input(yes, 7100);
  assert.equal(save.coins, 0);
  assert.equal(guard.asking, false);
});

test('settings back: order', () => {
  const guard = createResetGuard(() => assert.fail('Back must never confirm'));
  const press = { kind: 'down', x: 565, y: 1220, id: 1 } as const;
  guard.input(press, 0);
  assert.deepEqual(guard.back(), { kind: 'stay' });
  guard.step(4000);
  assert.equal(guard.asking, false);
  assert.equal(guard.active, false);
  guard.input(press, 4100);
  guard.step(7100);
  assert.equal(guard.asking, true);
  assert.deepEqual(guard.back(), { kind: 'stay' });
  assert.equal(guard.asking, false);
  assert.deepEqual(guard.back(), { kind: 'pop' });
});

test('settings persist: reload', () => {
  const now = '2026-12-22T00:00:00.000Z';
  const storage = memoryStorage();
  const original = newSave(now);
  let current = original;
  const saver = createSaver(save => writeSave(storage, save, now), () => {});
  const controller = createSettingsController({
    getSave: () => current,
    changeSave(next) { current = next; saver.change(next); },
    t: createI18n(STRINGS, original.lang).t,
  });
  for (const key of ['sound', 'music', 'vibrate', 'blood', 'shake', 'lang'] as const) {
    controller.action('settings.' + key);
    assert.notEqual(current[key], original[key]);
  }
  saver.flush();
  assert.deepEqual(loadSave(storage, now), { kind: 'ok', save: current });
});
