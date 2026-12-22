import { STRINGS } from '../../src/core/data/strings.ts';
import { readFileSync } from 'node:fs';
import { afterResult } from '../../src/app/story.ts';
import { createHomeController, RESULT_EXIT } from '../../src/app/home.ts';
import { PLAY_DESTINATION } from '../../src/app/title.ts';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { actionFor, faceAt, homeLeave, HOME_LEAVE_ASK, homeBack, homePress, homeBars, homeView, markMedalsSeen, starBar, uniformLook } from '../../src/app/home.ts';
import { newSave } from '../../src/app/save.ts';
import { statusFor } from '../../src/app/daily.ts';
import { SCREENS } from '../../src/app/screens.ts';

const TODAY = '2025-03-01';

test('home totals: sum', () => {
  const save = { ...newSave(), coins: 258, stars: { 1: 3, 9: 1, 20: 2, 21: 3 } };
  const { coins, stars, maxStars } = homeView(save, TODAY);
  assert.deepEqual({ coins, stars, maxStars }, { coins: 258, stars: 6, maxStars: 60 });
  assert.deepEqual(homeView(save, TODAY), homeView(save, TODAY));

  const allStars = Object.fromEntries(Array.from({ length: 20 }, (_, index) => [index + 1, 3]));
  assert.equal(homeView({ ...save, stars: allStars }, TODAY).stars, 60);
});

test('home lock: endless', () => {
  const save = newSave();
  assert.equal(homeView(save, TODAY).endlessOpen, false);
  assert.equal(homeView({ ...save, stars: { 9: 3 } }, TODAY).endlessOpen, false);
  assert.equal(homeView({ ...save, stars: { 10: 0 } }, TODAY).endlessOpen, false);
  assert.equal(homeView({ ...save, stars: { 10: 1 } }, TODAY).endlessOpen, true);
  assert.equal(homeView({ ...save, stars: { 20: 3 } }, TODAY).endlessOpen, false);
});

test('home badge: daily', () => {
  const save = newSave();
  assert.equal(homeView(save, TODAY).dailyBadge, true);

  const yesterday = { ...save, daily: { ...save.daily, lastDay: '2025-02-28' } };
  assert.equal(homeView(yesterday, TODAY).dailyBadge, true);

  const claimed = { ...yesterday, daily: { ...yesterday.daily, lastDay: TODAY } };
  assert.equal(homeView(claimed, TODAY).dailyBadge, false);
  assert.equal(homeView({ ...save, daily: { ...save.daily, lastDay: '2025-03-02' } }, TODAY).dailyBadge, false);
});

test('home badge: medals', () => {
  const save = newSave();
  assert.equal(homeView(save, TODAY).medalBadge, 0);
  const medals = { first: TODAY, marksman: TODAY };
  assert.equal(homeView({ ...save, medals }, TODAY).medalBadge, 2);
  const seen = ['tut.move', 'story.intro', 'medal:first', 'marksman'];
  assert.equal(homeView({ ...save, medals, seen }, TODAY).medalBadge, 1);
});

test('home badge: cleared', () => {
  const medals = { first: '2024-01-01', marksman: TODAY, summit: '2024-12-31' };
  const seen = ['tut.move', 'medal:first', 'story.intro'];
  const save = { ...newSave(), medals, seen };
  const opened = markMedalsSeen(save);
  assert.notEqual(opened, save);
  assert.deepEqual(save.seen, ['tut.move', 'medal:first', 'story.intro']);
  assert.deepEqual(opened.seen, [...seen, 'medal:marksman', 'medal:summit']);
  assert.equal(opened.medals, medals);
  assert.equal(homeView(opened, TODAY).medalBadge, 0);
  assert.equal(markMedalsSeen(opened), opened);
});

test('home actions: all buttons', () => {
  const home = SCREENS.find(({ id }) => id === 'home');
  assert.ok(home);
  const buttons = home.elements.filter(({ kind }) => kind === 'button');
  assert.deepEqual(buttons.map(({ content }) => actionFor(content)),
    ['missions', 'endless', 'shop', 'medals', 'records', 'daily', 'settings']);
  for (const { kind, content } of home.elements) {
    if (kind !== 'button') assert.equal(actionFor(content), null);
  }
  assert.equal(actionFor('menu.unknown'), null);
});

test('home route: from play', () => {
  assert.equal(PLAY_DESTINATION, 'home');
  assert.ok(SCREENS.some(item => item.id === PLAY_DESTINATION));
});

test('home route: from result', () => {
  const save = newSave();
  assert.equal(afterResult({ missionId: 10, won: false }, save, RESULT_EXIT), 'home');
  assert.equal(afterResult({ missionId: 10, won: true }, save, RESULT_EXIT), 'end10');
  assert.match(readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8'), /RESULT_EXIT/);
});

test('home look: uniform', () => {
  const jungle = { body: '#4F6B3A', dark: '#34482A' };
  assert.deepEqual(uniformLook('jungle'), jungle);
  assert.deepEqual(uniformLook('snow'), { body: '#DDE3E8', dark: '#9AA6B2' });
  assert.deepEqual(uniformLook('unknown'), jungle);
});

test('home turn: 8 s', () => {
  assert.equal(faceAt(0), 0);
  assert.equal(faceAt(2), Math.PI / 2);
  assert.equal(faceAt(8), 0);
  assert.equal(faceAt(10), Math.PI / 2);
  assert.equal(faceAt(-2), Math.PI * 1.5);
  const beforeWrap = faceAt(7.999);
  assert.ok(beforeWrap > Math.PI && beforeWrap < Math.PI * 2);
});

test('home bars: coins', () => {
  const save = newSave();
  assert.equal(homeBars(save).coinText, '0');
  assert.equal(homeBars({ ...save, coins: 1234567 }).coinText, '1,234,567');
});

test('home bars: stars', () => {
  assert.deepEqual(starBar(0), { text: '0 / 60', fill: 0 });
  assert.deepEqual(starBar(30), { text: '30 / 60', fill: 0.5 });
  assert.deepEqual(starBar(60), { text: '60 / 60', fill: 1 });
  assert.equal(starBar(61).fill, 1);
  assert.equal(starBar(-1).fill, 0);
  assert.equal(starBar(NaN).fill, 0);
});

function homeFixture() {
  let save = { ...newSave(), medals: { found: '2026-12-22' } } as ReturnType<typeof newSave>;
  let writes = 0;
  const controller = createHomeController({
    getSave: () => save, today: () => TODAY, t: key => key, getPressed: () => undefined,
    update(next) { save = next; writes++; },
    portrait: () => true, reduced: () => true, dismiss() {},
  });
  return { controller, get writes() { return writes; }, get save() { return save; } };
}

test('home nav: missions', () => {
  const { controller } = homeFixture();
  controller.enter();
  assert.deepEqual(controller.action('menu.missions'), { kind: 'push', id: 'missions' });
});

test('home nav: four screens', () => {
  const fixture = homeFixture();
  for (const id of ['shop', 'medals', 'records', 'daily', 'medals']) {
    assert.deepEqual(fixture.controller.action('menu.' + id), { kind: 'push', id });
  }
  assert.deepEqual(fixture.save.seen, ['medal:found']);
  assert.equal(fixture.writes, 1);
});

test('home press: endless', () => {
  const save = newSave();
  assert.deepEqual(homePress('endless', homeView(save, TODAY)), {
    kind: 'locked', line: 'home.endless.locked', sound: 'locked',
  });
  assert.deepEqual(homePress('endless', homeView({ ...save, stars: { 10: 1 } }, TODAY)), { kind: 'push', id: 'endless' });
  const line = STRINGS['home.endless.locked'];
  assert.equal(line?.length, 3);
  assert.ok(line?.every(text => text.trim()));
});

test('home nav: settings and endless', () => {
  const { controller, save } = homeFixture();
  assert.deepEqual(controller.action('menu.settings'), { kind: 'push', id: 'settings' });
  assert.equal(controller.action('menu.endless').kind, 'stay');
  save.stars[10] = 1;
  controller.enter();
  assert.deepEqual(controller.action('menu.endless'), { kind: 'push', id: 'endless' });
});

test('home leave: asks', () => {
  const open = homeBack(false);
  assert.equal(open, true);
  assert.equal(homeBack(open), false);
  assert.equal(homeBack(open, 'no'), false);
  assert.equal(homeBack(false, 'no'), false);
  const view = homeView(newSave(), TODAY);
  assert.deepEqual(homePress('missions', view), { kind: 'push', id: 'missions' });
  for (const action of ['missions', 'endless', 'shop', 'medals', 'records', 'daily', 'settings'] as const) {
    assert.deepEqual(homePress(action, view, open), { kind: 'stay' });
  }
  assert.equal(HOME_LEAVE_ASK, 'home.leave.ask');
  const line = STRINGS[HOME_LEAVE_ASK];
  assert.equal(line?.length, 3);
  assert.ok(line?.every(text => text.trim()));
});

test('home leave: yes', () => {
  assert.match(readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8'), /homeBack\(/);
  const calls: string[] = [];
  const hooks = {
    flush: () => { calls.push('flush'); },
    exit: () => { calls.push('exit'); },
  };
  assert.equal(homeLeave(homeBack(false), false, hooks), false);
  assert.equal(homeLeave(false, true, hooks), false);
  assert.deepEqual(calls, []);
  assert.equal(homeLeave(homeBack(false), true, hooks), false);
  assert.deepEqual(calls, ['flush', 'exit']);
});

test('home refresh: return', () => {
  const { controller, save } = homeFixture();
  controller.enter();
  assert.equal(controller.view.dailyBadge, true);
  assert.equal(controller.view.medalBadge, 1);
  controller.leave();
  save.coins += 45;
  save.stars[1] = 2;
  save.daily.lastDay = TODAY;
  save.seen.push('medal:found');
  controller.enter();
  assert.equal(controller.view.coins, save.coins);
  assert.equal(controller.view.stars, 2);
  assert.equal(controller.view.dailyBadge, false);
  assert.equal(controller.view.medalBadge, 0);
});

test('home badge: follows daily status', () => {
  for (const lastDay of ['2025-02-01', TODAY, '2025-03-02']) {
    const save = newSave();
    save.daily.lastDay = lastDay;
    save.daily.streakDay = 7;
    const status = statusFor(save.daily, TODAY);
    assert.equal(homeView(save, TODAY).dailyBadge, status.kind === 'ready');
  }
});
