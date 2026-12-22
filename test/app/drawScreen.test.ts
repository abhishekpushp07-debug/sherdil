import assert from 'node:assert/strict';
import { test } from 'node:test';
import { drawScreen } from '../../src/app/drawScreen.ts';
import type { Box, Element, ScreenDef } from '../../src/app/screens.ts';
import type { Ctx } from '../../src/render/primitives.ts';

function screen(...elements: Element[]): ScreenDef {
  return { id: 'fixture', title: 'fixture', how: 'fixture', elements };
}

type Call = { kind: 'box' | 'edge'; bounds: readonly [number, number, number, number] }
  | { kind: 'text'; value: string; x: number; y: number; bold: boolean; align: CanvasTextAlign };

function recordingContext(): { ctx: Ctx; calls: Call[] } {
  const calls: Call[] = [];
  let bounds: [number, number, number, number] = [0, 0, 0, 0];
  const ctx: Pick<Ctx, 'font' | 'textAlign' | 'beginPath' | 'rect' | 'roundRect' | 'fill' | 'stroke' | 'fillText' | 'save' | 'restore'> = {
    font: '',
    textAlign: 'left',
    save() {},
    restore() {},
    beginPath() {},
    rect(x, y, w, h) { bounds = [x, y, w, h]; },
    roundRect(x, y, w, h) { bounds = [x, y, w, h]; },
    fill() { calls.push({ kind: 'box', bounds }); },
    stroke() { calls.push({ kind: 'edge', bounds }); },
    fillText(value, x, y) { calls.push({ kind: 'text', value, x, y, bold: ctx.font.startsWith('700 '), align: ctx.textAlign }); },
  };
  return { ctx: ctx as unknown as Ctx, calls };
}

test('drawScreen: draws panel and text', () => {
  const { ctx, calls } = recordingContext();
  drawScreen(ctx, screen(
    { kind: 'panel', content: 'unused', x: 10, y: 20, w: 220, h: 80 },
    { kind: 'text', content: 'title', x: 20, y: 30, w: 180, h: 60 },
  ), (key) => `Localized ${key}`);

  assert.deepEqual(calls, [
    { kind: 'box', bounds: [10, 20, 220, 80] },
    { kind: 'text', value: 'Localized title', x: 110, y: 60, bold: false, align: 'center' },
  ]);
});

test('drawScreen: draws a button', () => {
  const { ctx, calls } = recordingContext();
  drawScreen(ctx, screen({ kind: 'button', content: 'continue', x: 80, y: 600, w: 240, h: 72 }), () => 'Continue');
  assert.deepEqual(calls, [
    { kind: 'box', bounds: [80, 600, 240, 72] },
    { kind: 'edge', bounds: [80, 600, 240, 72] },
    { kind: 'text', value: 'Continue', x: 200, y: 636, bold: true, align: 'center' },
  ]);
});

test('drawScreen: draws a bar', () => {
  const view = screen({ kind: 'bar', content: 'progress', x: 10, y: 20, w: 200, h: 40 });
  const { ctx, calls } = recordingContext();
  drawScreen(ctx, view, (key) => key, { values: { progress: { fraction: 0.5, caption: 'Half complete' } } });
  assert.deepEqual(calls, [
    { kind: 'box', bounds: [10, 20, 200, 40] },
    { kind: 'box', bounds: [10, 20, 100, 40] },
    { kind: 'text', value: 'Half complete', x: 110, y: 40, bold: true, align: 'center' },
  ]);

  const overflow = recordingContext();
  drawScreen(overflow.ctx, view, (key) => key, { values: { progress: { fraction: 2, caption: '' } } });
  assert.deepEqual(overflow.calls, [
    { kind: 'box', bounds: [10, 20, 200, 40] },
    { kind: 'box', bounds: [10, 20, 200, 40] },
  ]);
});

test('drawScreen: draws a icon', () => {
  const { ctx, calls } = recordingContext();
  const icon: Element = { kind: 'icon', content: 'registered', x: 10, y: 20, w: 80, h: 60 };
  const painted: Box[] = [];
  drawScreen(ctx, screen(icon, { ...icon, x: 110, content: 'missing' }), (key) => key, {
    icons: { registered: (destination, area) => {
      assert.equal(destination, ctx);
      painted.push(area);
    } },
  });
  assert.deepEqual(painted, [icon]);
  assert.deepEqual(calls, [
    { kind: 'box', bounds: [110, 20, 80, 60] },
    { kind: 'edge', bounds: [110, 20, 80, 60] },
  ]);
});

test('drawScreen: draws a list', () => {
  const element: Element = { kind: 'list', content: 'entries', x: 10, y: 20, w: 240, h: 164 };
  const options = { lists: { entries: { columns: 2, rows: ['First', 'Second', 'Third'] } } };
  const { ctx, calls } = recordingContext();
  drawScreen(ctx, screen(element), (key) => key, options);
  assert.deepEqual(calls, [
    { kind: 'box', bounds: [10, 20, 110, 72] },
    { kind: 'text', value: 'First', x: 65, y: 56, bold: false, align: 'center' },
    { kind: 'box', bounds: [140, 20, 110, 72] },
    { kind: 'text', value: 'Second', x: 195, y: 56, bold: false, align: 'center' },
    { kind: 'box', bounds: [10, 112, 110, 72] },
    { kind: 'text', value: 'Third', x: 65, y: 148, bold: false, align: 'center' },
  ]);

  const short = recordingContext();
  drawScreen(short.ctx, screen({ ...element, h: 163 }), (key) => key, options);
  assert.deepEqual(short.calls, calls.slice(0, 4));
});
