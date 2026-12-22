import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import recipes from '../../design/sfx.json' with { type: 'json' };
import { afterWin, canSkip, creditsRoll, endingFor, endingNext, flagBands, flagPose, GROUND_Y, markPart2, part2Due, poleTop, replayPlan, soldierPoint, toneDue } from '../../src/app/endings.ts';
import { newSave } from '../../src/app/save.ts';
import { pop, push, replace, top } from '../../src/app/stack.ts';
import { setFor } from '../../src/app/story.ts';
import { canShowAd } from '../../src/platform/ads.ts';
import { play, SFX } from '../../src/web/audio.ts';

test('flag: unfold takes two seconds', () => {
  assert.deepEqual(flagPose(-1), { walk: 0, pole: 0, cloth: 0, done: false });
  assert.deepEqual(flagPose(1.5), { walk: 0.5, pole: 0, cloth: 0, done: false });
  assert.deepEqual(flagPose(3), { walk: 1, pole: 0, cloth: 0, done: false });
  assert.deepEqual(flagPose(3.75), { walk: 1, pole: 0.5, cloth: 0, done: false });
  assert.deepEqual(flagPose(4.5), { walk: 1, pole: 1, cloth: 0, done: false });
  assert.deepEqual(flagPose(5.5), { walk: 1, pole: 1, cloth: 0.5, done: false });
  assert.deepEqual(flagPose(6.5), { walk: 1, pole: 1, cloth: 1, done: false });
  assert.equal(flagPose(7.9).done, false);
  assert.deepEqual(flagPose(8), { walk: 1, pole: 1, cloth: 1, done: true });
  assert.deepEqual(flagPose(100), flagPose(8));
  assert.deepEqual(flagPose(NaN), flagPose(0));
  assert.equal(canSkip(1.9), false);
  assert.equal(canSkip(2), true);
  assert.equal(canSkip(NaN), false);
});

test('flag: soldier walks to the top', () => {
  assert.deepEqual(soldierPoint(0), { x: 320, y: 860 });
  assert.deepEqual(soldierPoint(1.5), { x: 320, y: 710 });
  const summit = soldierPoint(3);
  assert.deepEqual(summit, { x: 320, y: 560 });
  for (const time of [3.1, 4.5, 6.5, 8, 9]) assert.deepEqual(soldierPoint(time), summit);
});

test('flag: one long tone', t => {
  const crossings = [];
  for (let i = 1; i <= 80; i++) if (toneDue((i - 1) / 10, i / 10)) crossings.push(i / 10);
  assert.deepEqual(crossings, [4.5]);
  assert.equal(toneDue(4.4, 4.7), true);
  assert.equal(toneDue(4.7, 4.5), false);
  assert.equal(toneDue(4.5, 4.5), false);

  const recipe = recipes.find(({ name }) => name === 'tiranga');
  assert.ok(recipe);
  const { wave, from, to, secs, gain } = recipe;
  assert.deepEqual(SFX.tiranga, { wave, from, to, secs, gain });
  const node = { connect() {}, disconnect() {} };
  const param = { setValueAtTime() {}, exponentialRampToValueAtTime() {} };
  let starts = 0;
  const context = {
    state: 'running', currentTime: 0, destination: {},
    createDynamicsCompressor: () => ({ ...node, threshold: {}, knee: {}, ratio: {}, attack: {}, release: {} }),
    createGain: () => ({ ...node, gain: { ...param } }),
    createOscillator: () => ({ ...node, frequency: { ...param }, start() { starts++; }, stop() {} }),
  };
  const original = Object.getOwnPropertyDescriptor(globalThis, 'AudioContext');
  Object.defineProperty(globalThis, 'AudioContext', { configurable: true, value: function () { return context; } });
  t.after(() => {
    if (original) Object.defineProperty(globalThis, 'AudioContext', original);
    else Reflect.deleteProperty(globalThis, 'AudioContext');
  });
  play('tiranga');
  assert.equal(starts, 1);
});

test('flag: saffron on top and upright', () => {
  const source = readFileSync('src/render/flag.ts', 'utf8');
  assert.ok(source.includes('flagBands(') && !source.includes('rotate('));
  for (const time of [0, 3, 4.4, 4.5]) assert.deepEqual(flagBands(time), []);
  for (const [time, width, bandHeight] of [[5.5, 117, 26], [6.5, 234, 52], [9, 234, 52]] as const) {
    assert.deepEqual(flagBands(time), [
      { colour: 'saffron', x: 360, y: 238, w: width, h: bandHeight },
      { colour: 'white', x: 360, y: 238 + bandHeight, w: width, h: bandHeight },
      { colour: 'green', x: 360, y: 238 + 2 * bandHeight, w: width, h: bandHeight },
    ]);
    assert.equal(width / (3 * bandHeight), 3 / 2);
  }
  for (let tick = 46; tick <= 80; tick++) {
    const [saffron, white, green] = flagBands(tick / 10);
    assert.ok(saffron && white && green);
    assert.ok(saffron.y < white.y && white.y < green.y);
    assert.equal(saffron.x, 360);
    assert.equal(white.x, saffron.x);
    assert.equal(green.x, saffron.x);
  }
});

test('flag: cloth never touches the ground', () => {
  assert.ok(readFileSync('src/render/flag.ts', 'utf8').includes('GROUND_Y'));
  assert.equal(GROUND_Y, 560);
  assert.equal(poleTop(3), GROUND_Y);
  assert.equal(poleTop(3.75), 399);
  assert.equal(poleTop(4.5), 238);
  assert.equal(poleTop(8), 238);
  for (let tick = 0; tick <= 80; tick++) {
    const time = tick / 10;
    for (const band of flagBands(time)) {
      assert.equal(poleTop(time), 238);
      assert.ok(band.y >= poleTop(time));
      assert.ok(band.y + band.h < GROUND_Y);
      assert.ok(band.y + band.h < 960);
    }
  }
});

test('endings: flag comes before the result', () => {
  assert.ok(readFileSync('src/web/main.ts', 'utf8').includes('afterWin('));
  const save = { ...newSave(), stars: { 10: 2 }, seen: ['story.intro'] };
  assert.equal(setFor({ kind: 'won', mission: 10 }, save), 'end10');
  const ending = afterWin(10, true, save);
  assert.equal(ending.show, 'flag');
  assert.deepEqual(ending.save.seen, ['story.intro', 'story.end10']);
  assert.deepEqual(ending.save.stars, { 10: 2 });
  assert.deepEqual(save.seen, ['story.intro']);
  assert.equal(setFor({ kind: 'won', mission: 10 }, ending.save), null);
  assert.deepEqual(afterWin(10, false, save), { show: 'none', save });
});

test('endings: homecoming comes before the result', () => {
  const save = { ...newSave(), stars: { 20: 3 }, seen: ['story.intro', 'story.end10'] };
  assert.equal(setFor({ kind: 'won', mission: 20 }, save), 'end20');
  const ending = afterWin(20, true, save);
  assert.equal(ending.show, 'end20');
  assert.deepEqual(ending.save.seen, ['story.intro', 'story.end10', 'story.end20']);
  assert.deepEqual(ending.save.stars, { 20: 3 });
  assert.deepEqual(save.seen, ['story.intro', 'story.end10']);
  assert.equal(setFor({ kind: 'won', mission: 20 }, ending.save), null);
  assert.deepEqual(afterWin(20, false, save), { show: 'none', save });
});

test('endings: part two cards after first win', () => {
  assert.ok(readFileSync('src/web/main.ts', 'utf8').includes('part2Due('));
  const save = { ...newSave(), stars: { 10: 2 }, seen: ['story.intro'] };
  const ending = afterWin(10, true, save);
  assert.equal(ending.show, 'flag');
  assert.equal(part2Due(ending.save), true);
  assert.equal(part2Due({ ...ending.save, seen: [...ending.save.seen, 'story.part2'] }), false);
  assert.equal(part2Due(newSave()), false);
});

test('endings: part two cards show once', () => {
  assert.ok(readFileSync('src/web/main.ts', 'utf8').includes('markPart2('));
  const save = { ...newSave(), stars: { 10: 2 }, seen: ['story.intro', 'story.end10'] };
  assert.equal(part2Due(save), true);
  const marked = markPart2(save);
  assert.equal(markPart2(marked), marked);
  assert.equal(part2Due(marked), false);
  assert.deepEqual(marked.seen, ['story.intro', 'story.end10', 'story.part2']);
  assert.deepEqual(save.seen, ['story.intro', 'story.end10']);
});

test('credits: roll moves up and ends', () => {
  const height = 220;
  assert.deepEqual(creditsRoll(0, height), { y: 1280, done: false });
  assert.deepEqual(creditsRoll(1, height), { y: 1220, done: false });
  assert.deepEqual(creditsRoll(12, height), { y: 560, done: false });
  assert.deepEqual(creditsRoll(24, height), { y: -160, done: false });
  assert.deepEqual(creditsRoll(25, height), { y: -220, done: true });
  assert.deepEqual(creditsRoll(30, height), { y: -220, done: true });
});

test('endings: homecoming leads to credits then result', () => {
  assert.ok(readFileSync('src/web/main.ts', 'utf8').includes('endingNext('));
  const onCard = push(['result'], 'story');
  const next = endingNext('homecoming');
  assert.equal(next, 'credits');
  const onCredits = replace(onCard, next);
  assert.deepEqual(onCredits, ['result', 'credits']);
  assert.equal(top(pop(onCredits)), endingNext('credits'));
  assert.equal(endingNext('credits'), 'result');
});

test('endings: replay returns to credits', () => {
  assert.ok(readFileSync('src/web/main.ts', 'utf8').includes('replayPlan('));
  const flag = replayPlan('flag');
  const homecoming = replayPlan('homecoming');
  assert.deepEqual(flag, { show: 'flag', returnTo: 'credits' });
  assert.deepEqual(homecoming, { show: 'story', set: 'end20', returnTo: 'credits' });
  for (const plan of [flag, homecoming]) {
    const replay = push(['credits'], plan.show);
    assert.equal(top(pop(replay)), plan.returnTo);
  }
});

test('ads: never on flag, story or credits', () => {
  for (const id of ['flag', 'story', 'credits', 'tribute', 'title']) assert.equal(canShowAd(id), false, id);
  assert.equal(canShowAd('win'), true);
});

test('endings: only wins of 10 and 20 trigger', () => {
  for (let id = 1; id <= 21; id++) {
    const won = id === 10 ? 'flag' : id === 20 ? 'homecoming' : 'none';
    assert.equal(endingFor(id, true).kind, won, `mission ${id} win`);
    assert.equal(endingFor(id, false).kind, 'none', `mission ${id} loss`);
  }
});
