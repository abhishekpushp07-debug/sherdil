import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { drawPause, pauseAreas, pauseHit, pauseToggleBoxes } from '../../src/app/pause-view.ts';
import { pauseStep } from '../../src/app/pause.ts';
import { SCREENS } from '../../src/app/screens.ts';
import { STRINGS, tr } from '../../src/core/data/strings.ts';
import type { Ctx } from '../../src/render/primitives.ts';

test('pause: strings in three languages', () => {
  for (const key of ['pause.title', 'pause.resume', 'pause.restart', 'pause.leave', 'pause.ask', 'pause.yes', 'pause.no']) {
    const row = STRINGS[key];
    assert.equal(row?.length, 3, key);
    assert.ok(row?.every(line => line.trim().length > 0), key);
  }
});

test('pause: design list uses keys', () => {
  const pause = SCREENS.find(({ id }) => id === 'pause');
  assert.ok(pause);
  const labels = pause.elements.filter(({ kind }) => kind === 'text' || kind === 'button').map(({ content }) => content);
  assert.deepEqual(labels, ['pause.title', 'pause.resume', 'pause.restart', 'pause.leave']);
  for (const label of labels) assert.ok(Object.hasOwn(STRINGS, label), label);
});

function drawingSpy() {
  const ctx = createCanvas(720, 1280).getContext('2d') as unknown as Ctx;
  const labels: string[] = [];
  ctx.fillText = label => { labels.push(label); };
  return { ctx, labels };
}

const toggles = { sound: true, music: false };

test('pause: panel writes title and buttons', () => {
  const { ctx, labels } = drawingSpy();
  const t = tr(1);
  drawPause(ctx, { kind: 'running' }, toggles, t);
  assert.equal(labels.length, 0);
  assert.equal(ctx.getImageData(0, 0, 1, 1).data[3], 0);

  drawPause(ctx, { kind: 'paused' }, toggles, t);
  for (const key of ['pause.title', 'pause.resume', 'pause.restart', 'pause.leave']) {
    assert.ok(labels.includes(t(key)), key);
  }
  assert.ok((ctx.getImageData(0, 0, 1, 1).data[3] ?? 0) > 0);
});

test('pause: countdown writes the number', () => {
  const { ctx, labels } = drawingSpy();
  const t = tr(2);
  drawPause(ctx, { kind: 'countdown', seconds: 3 }, toggles, t);
  drawPause(ctx, { kind: 'countdown', seconds: 0.6 }, toggles, t);
  assert.deepEqual(labels, ['3', '1']);
});

test('pause: taps map to buttons', () => {
  const paused = { kind: 'paused' } as const;
  assert.deepEqual(pauseAreas(paused).map(({ action }) => action), ['resume', 'restart', 'leave', 'sound', 'music']);
  assert.equal(pauseHit(paused, 360, 545), 'resume');
  assert.equal(pauseHit(paused, 360, 655), 'restart');
  assert.equal(pauseHit(paused, 360, 765), 'leave');
  assert.equal(pauseHit(paused, 200, 820), 'sound');
  assert.equal(pauseHit(paused, 360, 890), 'music');
  assert.equal(pauseHit(paused, 360, 891), null);
  assert.equal(pauseHit(paused, 360, 600), null);
  assert.equal(pauseHit({ kind: 'countdown', seconds: 2 }, 360, 545), null);
  assert.deepEqual(pauseToggleBoxes(), {
    sound: { x: 160, y: 830, w: 200, h: 50 }, music: { x: 360, y: 830, w: 200, h: 50 },
  });
});

test('pause: restart asks once', () => {
  const paused = { kind: 'paused' } as const;
  assert.equal(pauseHit(paused, 360, 655), 'restart');
  const confirm = pauseStep(paused, 'restart');
  assert.equal(confirm.kind, 'confirm');
  assert.deepEqual(pauseAreas(confirm).map(({ action }) => action), ['no', 'yes']);
  assert.equal(pauseHit(confirm, 360, 545), 'no');
  assert.equal(pauseHit(confirm, 360, 655), null);
  assert.equal(pauseHit(confirm, 360, 765), 'yes');
  assert.equal(pauseHit(confirm, 200, 850), null);
  assert.deepEqual(pauseStep(confirm, 'no'), paused);
  assert.equal(pauseHit(paused, 360, 765), 'leave');

  const { ctx, labels } = drawingSpy();
  const t = tr(2);
  drawPause(ctx, confirm, toggles, t);
  assert.deepEqual(labels, [t('pause.ask'), t('pause.yes'), t('pause.no')]);
});
