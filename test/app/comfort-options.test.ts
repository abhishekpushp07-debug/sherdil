import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { loadSave, newSave, writeSave } from '../../src/app/save.ts';
import { SCREENS } from '../../src/app/screens.ts';
import { actionFor, createComfortController, createSettingsController, toggleComfort } from '../../src/app/settings.ts';
import { press, release, startStory, tick as tickStory } from '../../src/app/story.ts';
import { heartbeat } from '../../src/audio/sfx.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { buzz } from '../../src/platform/haptics.ts';
import { memoryStorage } from '../../src/platform/storage.ts';
import { fxNew, fxStep, hurtAlpha } from '../../src/render/fx.ts';
import { DEFAULT_COMFORT, formatNumber, skipProgress, skipSeconds } from '../../src/render/comfort.ts';

test('comfort: hurt edge does not strobe', () => {
  const fx = fxNew();
  const starts: number[] = [];
  const beats: number[] = [];
  for (let tick = 1; tick <= 90; tick++) {
    fxStep(fx, [{ type: 'hurt', amount: 1 }]);
    if (hurtAlpha(fx.hurt) === 0.55) starts.push(tick);
    if (heartbeat(true, tick)) beats.push(tick);
  }

  assert.equal(starts[0], 1);
  assert.ok(starts.length > 1);
  assert.ok(starts.slice(1).every((start, index) => (start - starts[index]!) * DT >= 0.34));
  assert.deepEqual(beats, [30, 60, 90]);
  const isolated = fxNew();
  fxStep(isolated, [{ type: 'hurt', amount: 1 }]);
  assert.equal(isolated.hurt, 0.35);
  for (let tick = 0; tick < 11; tick++) fxStep(isolated, []);
  assert.equal(isolated.hurt, 0);
});

test('comfort: skip times are 0.5, 1 and 2 seconds', () => {
  for (const [choice, seconds] of [['short', 0.5], ['normal', 1], ['long', 2]] as const) {
    assert.equal(skipSeconds(choice), seconds);
    assert.equal(skipProgress(0, choice), 0);
    assert.equal(skipProgress(seconds / 2, choice), 0.5);
    assert.equal(skipProgress(seconds, choice), 1);
    assert.equal(skipProgress(seconds * 2, choice), 1);
  }
  assert.equal(skipProgress(-0.5, 'short'), 0);
  assert.equal(skipProgress(NaN, 'normal'), 0);
});

test('comfort: a long choice needs two seconds to skip', () => {
  const heldAt = 500;
  const held = press(startStory('intro'), heldAt);
  const holdMs = skipSeconds('long') * 1000;
  assert.equal(tickStory(held, heldAt + 1999, holdMs), null);
  const early = release(held, heldAt + 1999, holdMs);
  assert.equal(early.kind, 'card');
  if (early.kind === 'card') assert.equal(early.index, 1);
  assert.equal(tickStory(held, heldAt + 2000, holdMs)?.kind, 'done');
  assert.equal(release(held, heldAt + 2000, holdMs).kind, 'done');
  assert.equal(tickStory(held, heldAt + 1000)?.kind, 'done');
});

test('comfort: vibration off never buzzes', () => {
  const pulses: number[] = [];
  const vibrate = (milliseconds: number) => pulses.push(milliseconds);
  buzz(vibrate, false, 10);
  buzz(vibrate, true, 40);
  buzz(vibrate, false, 70);
  assert.deepEqual(pulses, [40]);
  assert.doesNotThrow(() => buzz(undefined, true, 10));
  assert.doesNotThrow(() => buzz(() => { throw new Error('Vibration unavailable'); }, true, 10));

  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /buzz\(haptics, preferences\.vibrate, 10\)/);
  assert.doesNotMatch(main, /\bhaptics(?:\s*\.(?:buzz|vibrate))?\s*\(|\.vibrate(?:\?\.)?\s*\(/);
});

test('comfort: 125000 shows as 1,25,000', () => {
  assert.equal(formatNumber(125000, 'latin'), '1,25,000');
  assert.equal(formatNumber(125000, 'hindi'), '१,२५,०००');
  assert.equal(formatNumber(0, 'latin'), '0');
  assert.equal(formatNumber(0, 'hindi'), '०');
  assert.equal(formatNumber('03:12', 'latin'), '03:12');
  assert.equal(formatNumber('03:12', 'hindi'), '०३:१२');
  assert.equal(formatNumber(12345, 'latin'), '12,345');
  assert.equal(formatNumber(-1790468.5, 'hindi'), '-१७,९०,४६८.५');
  assert.equal(formatNumber('1,25,000', 'hindi'), '१,२५,०००');
});

test('comfort: words in three languages', () => {
  const keys = ['settings.comfort', 'comfort.lessShake', 'comfort.bigText', 'comfort.leftPause',
    'comfort.holdSkip', 'comfort.numbers', 'comfort.short', 'comfort.normal', 'comfort.long',
    'comfort.latin', 'comfort.hindi'];
  for (const key of keys) {
    const row = STRINGS[key];
    assert.ok(row, key);
    assert.equal(row.length, 3, key);
    for (const label of row) assert.ok(label.trim().length > 0 && label.length < 24, `${key}: ${label}`);
    assert.match(row[1], /\p{Script=Devanagari}/u, key);
  }
});

test('comfort: screen list has five rows', () => {
  const screen = SCREENS.find(({ id }) => id === 'comfort');
  assert.ok(screen);
  assert.deepEqual(screen.elements.filter(({ kind }) => kind === 'list').map(row => row.content),
    ['comfort.lessShake', 'comfort.bigText', 'comfort.leftPause', 'comfort.holdSkip', 'comfort.numbers']);
  assert.ok(screen.elements.some(element => element.kind === 'button' && element.content === 'menu.back'));

  const settings = SCREENS.find(({ id }) => id === 'settings');
  const button = settings?.elements.find(element => element.kind === 'button' && element.content === 'settings.comfort');
  const info = settings?.elements.find(element => element.content === 'value:info');
  assert.ok(button && info && button.y + button.h <= info.y);
  const controller = createSettingsController({ getSave: newSave, t: key => key });
  assert.equal(actionFor(button.content), 'comfort');
  assert.deepEqual(controller.action(button.content), { kind: 'push', id: 'comfort' });
});

test('comfort: each row writes the save', () => {
  const storage = memoryStorage();
  const now = '2026-12-22T00:00:00.000Z';
  const initial = newSave(now);
  let current = initial;
  let writes = 0;
  const controller = createComfortController({
    getSave: () => current,
    t: key => STRINGS[key]?.[2] ?? key,
    changeSave(next) {
      writes++;
      assert.equal(writeSave(storage, next, now).kind, 'ok');
      current = next;
    },
  });
  const entries = [
    ['lessShake', true], ['bigText', true], ['leftPause', true], ['holdSkip', 'long'], ['numbers', 'hindi'],
  ] as const;
  for (const [row, value] of entries) {
    const previous = current;
    const priorValues = { ...previous.comfort };
    assert.deepEqual(controller.action(`comfort.${row}`), { kind: 'stay' });
    assert.notEqual(current, previous);
    assert.notEqual(current.comfort, previous.comfort);
    assert.deepEqual(previous.comfort, priorValues);
    const reloaded = loadSave(storage, now);
    assert.equal(reloaded.kind, 'ok');
    if (reloaded.kind !== 'ok') assert.fail('Missing comfort save');
    assert.deepEqual(reloaded.save.comfort, { ...priorValues, [row]: value });
    current = reloaded.save;
  }
  assert.equal(writes, entries.length);
  current = toggleComfort(current, 'holdSkip');
  assert.equal(current.comfort.holdSkip, 'short');
  assert.equal(toggleComfort(current, 'holdSkip').comfort.holdSkip, 'normal');
  assert.equal(toggleComfort(current, 'numbers').comfort.numbers, 'latin');
  assert.deepEqual(initial.comfort, DEFAULT_COMFORT);
  assert.deepEqual(controller.action('menu.back'), { kind: 'pop' });
  assert.equal(writes, entries.length);

  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /comfort:\s*createComfortController\(/);
});
