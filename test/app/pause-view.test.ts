import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { drawPause } from '../../src/app/pause-view.ts';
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
