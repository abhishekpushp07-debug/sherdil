import { box, PAL, text, type Ctx } from '../render/primitives.ts';
import type { ScreenDef } from './screens.ts';

type BarValue = { readonly fraction: number; readonly caption: string };

export type ScreenDrawOptions = {
  readonly values?: Readonly<Record<string, BarValue>>;
};

export function drawScreen(c: Ctx, screen: ScreenDef, label: (content: string) => string, options?: ScreenDrawOptions): void {
  for (const { kind, content, x, y, w, h } of screen.elements) {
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
      case 'icon':
      case 'list':
        break;
    }
  }
}
