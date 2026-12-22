import { box, PAL, text, type Ctx } from '../render/primitives.ts';
import type { Box, ScreenDef } from './screens.ts';

type BarValue = { readonly fraction: number; readonly caption: string };
type IconPainter = (ctx: Ctx, area: Box) => void;
type ListContent = { readonly columns: number; readonly rows: readonly string[] };

export type ScreenDrawOptions = {
  readonly values?: Readonly<Record<string, BarValue>>;
  readonly icons?: Readonly<Record<string, IconPainter>>;
  readonly lists?: Readonly<Record<string, ListContent>>;
};

export function drawScreen(c: Ctx, screen: ScreenDef, label: (content: string) => string, options?: ScreenDrawOptions): void {
  for (const element of screen.elements) {
    const { kind, content, x, y, w, h } = element;
    switch (kind) {
      case 'panel':
        box(c, x, y, w, h, '#193743', undefined, 12);
        break;
      case 'text':
        text(c, label(content), x + w / 2, y + h / 2, 28, PAL.white, 'center');
        break;
      case 'button':
        box(c, x, y, w, h, '#2c4b57', PAL.ink, 12);
        text(c, label(content), x + w / 2, y + h / 2, 30, PAL.white, 'center', true);
        break;
      case 'bar': {
        box(c, x, y, w, h, '#1d3440', undefined, 6);
        const value = options?.values?.[content];
        if (!value) break;
        const filled = w * Math.max(0, Math.min(1, value.fraction));
        if (filled > 0) box(c, x, y, filled, h, '#3c675a', undefined, 6);
        if (value.caption) text(c, value.caption, x + w / 2, y + h / 2, Math.min(24, h * 0.72), PAL.white, 'center', true);
        break;
      }
      case 'icon': {
        const paint = options?.icons?.[content];
        if (paint) {
          c.save();
          paint(c, element);
          c.restore();
        } else {
          box(c, x, y, w, h, 'transparent', '#70909a', 8);
        }
        break;
      }
      case 'list': {
        const list = options?.lists?.[content];
        if (!list || !Number.isInteger(list.columns) || list.columns < 1) break;
        const gap = 20, tileHeight = 72;
        const tileWidth = (w - (list.columns - 1) * gap) / list.columns;
        if (tileWidth <= 0) break;

        for (const [index, row] of list.rows.entries()) {
          const top = y + Math.floor(index / list.columns) * (tileHeight + gap);
          if (top + tileHeight > y + h) break;
          const left = x + index % list.columns * (tileWidth + gap);
          box(c, left, top, tileWidth, tileHeight, '#244450', undefined, 10);
          text(c, row, left + tileWidth / 2, top + tileHeight / 2, 26, PAL.white, 'center');
        }
        break;
      }
    }
  }
}
