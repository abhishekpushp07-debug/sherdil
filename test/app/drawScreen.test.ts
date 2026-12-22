import assert from 'node:assert/strict';
import { test } from 'node:test';
import { drawScreen, labelFor } from '../../src/app/drawScreen.ts';
import { createI18n } from '../../src/app/i18n.ts';
import { SCREENS } from '../../src/app/screens.ts';
import type { Box, Element, ScreenDef } from '../../src/app/screens.ts';
import type { Ctx } from '../../src/render/primitives.ts';

function screen(...elements: Element[]): ScreenDef {
  return { id: 'fixture', title: 'fixture', how: 'fixture', elements };
}

type Call = { kind: 'box' | 'edge'; bounds: readonly [number, number, number, number] }
  | { kind: 'text'; value: string; x: number; y: number; bold: boolean; align: CanvasTextAlign };

function recordingContext(): { ctx: Ctx; calls: Call[]; sizes: number[] } {
  const calls: Call[] = [];
  const sizes: number[] = [];
  let bounds: [number, number, number, number] = [0, 0, 0, 0];
  const ctx: Pick<Ctx, 'font' | 'textAlign' | 'beginPath' | 'rect' | 'roundRect' | 'fill' | 'stroke' | 'fillText' | 'save' | 'restore' | 'measureText'> = {
    font: '',
    textAlign: 'left',
    save() {},
    restore() {},
    beginPath() {},
    rect(x, y, w, h) { bounds = [x, y, w, h]; },
    roundRect(x, y, w, h) { bounds = [x, y, w, h]; },
    fill() { calls.push({ kind: 'box', bounds }); },
    stroke() { calls.push({ kind: 'edge', bounds }); },
    fillText(value, x, y) {
      calls.push({ kind: 'text', value, x, y, bold: ctx.font.startsWith('700 '), align: ctx.textAlign });
      sizes.push(fontSize(ctx.font));
    },
    measureText(value) { return { width: value.length * fontSize(ctx.font) * 0.5 } as TextMetrics; },
  };
  return { ctx: ctx as unknown as Ctx, calls, sizes };
}

const fontSize = (font: string): number => Number.parseFloat(font.split(' ')[1] ?? '0');

test('drawScreen: draws panel and text', () => {
  const { ctx, calls } = recordingContext();
  drawScreen(ctx, screen(
    { kind: 'panel', content: 'unused', x: 10, y: 20, w: 220, h: 80 },
    { kind: 'text', content: 'title', x: 20, y: 30, w: 180, h: 60 },
  ), (key) => `Local ${key}`);

  assert.deepEqual(calls, [
    { kind: 'box', bounds: [10, 20, 220, 80] },
    { kind: 'text', value: 'Local title', x: 110, y: 60, bold: false, align: 'center' },
  ]);
});

test('drawScreen: labels follow the language', () => {
  const i18n = createI18n({ 'menu.title': ['Agla padav', 'अगला पड़ाव', 'Next stop'] }, 0);
  const values = { clock: '3:00' };
  const label = (content: string) => labelFor(content, i18n.t, values);
  const view = screen(
    { kind: 'text', content: 'menu.title', x: 20, y: 30, w: 240, h: 60 },
    { kind: 'text', content: 'value:clock', x: 20, y: 110, w: 240, h: 60 },
  );
  const { ctx, calls } = recordingContext();
  drawScreen(ctx, view, label);
  i18n.setLang(1);
  values.clock = '2:59';
  drawScreen(ctx, view, label);

  assert.deepEqual(calls.filter((call) => call.kind === 'text').map((call) => call.value),
    ['Agla padav', '3:00', 'अगला पड़ाव', '2:59']);
  assert.equal(label('value:missing'), '');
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

test('drawScreen: long labels stay inside', () => {
  const phrase = 'Field radio detachment';
  const panels: Element[] = [
    { kind: 'text', content: 'text', x: 0, y: 20, w: 168, h: 110 },
    { kind: 'button', content: 'button', x: 0, y: 160, w: 168, h: 110 },
    { kind: 'list', content: 'list', x: 0, y: 300, w: 168, h: 72 },
  ];
  const { ctx, calls, sizes } = recordingContext();
  drawScreen(ctx, screen(...panels), () => phrase, { lists: { list: { columns: 1, rows: [phrase] } } });
  const labels = calls.filter((call) => call.kind === 'text').map((call, i) => ({ ...call, size: sizes[i]! }));

  for (const area of panels) {
    const lines = labels.filter((label) => label.y >= area.y && label.y <= area.y + area.h);
    assert.ok(lines.length > 1, area.kind);
    assert.equal(lines.map((line) => line.value).join(' '), phrase);
    assert.ok(Math.abs((lines[0]!.y + lines.at(-1)!.y) / 2 - (area.y + area.h / 2)) <= 0.5);
    for (const [i, line] of lines.entries()) {
      assert.equal(line.x, area.x + area.w / 2);
      assert.ok(line.value.length * line.size * 0.5 <= area.w);
      if (i > 0) assert.ok(Math.abs(line.y - lines[i - 1]!.y - line.size * 1.3) < 1);
    }
  }
});

test('drawScreen: pressed button is scaled', () => {
  const { ctx, calls } = recordingContext();
  drawScreen(ctx, screen(
    { kind: 'button', content: 'first', x: 10, y: 20, w: 200, h: 100 },
    { kind: 'button', content: 'second', x: 10, y: 140, w: 200, h: 100 },
  ), (key) => key, { pressed: { content: 'first', elapsedMs: 60 } });

  assert.deepEqual(calls.filter((call) => call.kind === 'box'), [
    { kind: 'box', bounds: [15, 22.5, 190, 95] },
    { kind: 'box', bounds: [10, 140, 200, 100] },
  ]);
  assert.deepEqual(calls.filter((call) => call.kind === 'text').map(({ x, y }) => [x, y]), [[110, 70], [110, 190]]);
});

test('drawScreen: short HUD strips keep labels within their height', () => {
  for (const element of [
    { kind: 'text', content: 'hud.level', x: 100, y: 10, w: 120, h: 22 },
    { kind: 'text', content: 'A long label at small height', x: 100, y: 10, w: 152, h: 36 },
  ] as const) {
    const { ctx, calls, sizes } = recordingContext();
    drawScreen(ctx, screen(element), (key) => key);
    assert.ok(sizes.length > 0);
    for (const [i, item] of calls.entries()) {
      assert.equal(item.kind, 'text');
      assert.ok(item.y - sizes[i]! / 2 >= element.y);
      assert.ok(item.y + sizes[i]! / 2 <= element.y + element.h);
    }
  }
});

test('drawScreen: the inspector captions all shipped element kinds', () => {
  for (const def of SCREENS) for (const el of def.elements) {
    const { ctx, calls, sizes } = recordingContext();
    drawScreen(ctx, screen(el), key => key, { inspect: true });
    const lines = calls.filter(item => item.kind === 'text');
    assert.ok(lines.length, def.id + ' ' + el.kind);
    for (const [i, line] of lines.entries()) {
      assert.ok(line.y - sizes[i]! / 2 >= el.y);
      assert.ok(line.y + sizes[i]! / 2 <= el.y + el.h);
    }
  }
});

test('drawScreen: palette stays local to a screen', () => {
  const { ctx, sizes } = recordingContext();
  const title = screen({ kind: 'text', content: 'title', x: 0, y: 0, w: 600, h: 65 });
  const palette = { text: '#fff4de', button: '#29352c', buttonEdge: '#bc9e6f', row: '#24372e', rowEdge: '#54675b' };
  drawScreen(ctx, title, key => key, { heading: 'title', palette });
  assert.equal(ctx.fillStyle, palette.text);
  drawScreen(ctx, title, key => key);
  assert.equal(ctx.fillStyle, '#ffffff');
  assert.deepEqual(sizes, [40, 28]);
});
