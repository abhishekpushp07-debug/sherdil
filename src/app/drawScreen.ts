import { box, disc, PAL, text, type Ctx } from '../render/primitives.ts';
import { fitText } from './fitText.ts';
import { pressScale, type Box, type ScreenDef } from './screens.ts';

type BarValue = { readonly fraction: number; readonly caption: string };
type IconPainter = (ctx: Ctx, area: Box) => void;
type ListContent = { readonly columns: number; readonly rows: readonly string[] };

export type ScreenDrawOptions = {
  readonly inspect?: boolean;
  readonly values?: Readonly<Record<string, BarValue>>;
  readonly icons?: Readonly<Record<string, IconPainter>>;
  readonly lists?: Readonly<Record<string, ListContent>>;
  readonly pressed?: { readonly content: string; readonly elapsedMs: number };
  readonly heading?: string;
  readonly palette?: {
    readonly text: string;
    readonly button: string;
    readonly buttonEdge: string;
    readonly row: string;
    readonly rowEdge: string;
  };
};

export function labelFor(content: string, t: (key: string) => string, values: Readonly<Record<string, string>>): string {
  const prefix = 'value:';
  if (!content.startsWith(prefix)) return t(content);
  const key = content.slice(prefix.length);
  return Object.hasOwn(values, key) ? values[key] ?? '' : '';
}

function drawLabel(c: Ctx, label: string, { x, y, w, h }: Box, size: number, bold = false, color: string = PAL.white): void {
  if (w <= 0 || h <= 0) return;
  const width = w - 2 * Math.min(12, w / 8);
  const font = (px: number) => `${bold ? '700' : '500'} ${px}px system-ui, "Noto Sans Devanagari", "Noto Sans", "Inter", sans-serif`;
  const fitted = fitText((line, trialSize) => {
    c.font = font(trialSize);
    return c.measureText(line).width;
  }, label, width, Math.min(size, h / 1.3));
  const spacing = fitted.size * 1.3;
  // A shallow strip cannot grow another line. Canvas can fit the complete
  // caption to its allotted width without losing syllables or clipping its ends.
  const lines = spacing * fitted.lines.length <= h + 1e-8 ? fitted.lines : [label];
  const top = y + (h - (lines.length - 1) * spacing) / 2;
  c.font = font(fitted.size);
  c.fillStyle = color;
  c.textAlign = 'center';
  c.textBaseline = 'middle';
  for (const [i, line] of lines.entries()) {
    c.fillText(line, Math.round(x + w / 2), Math.round(top + i * spacing), width);
  }
}

export function drawScreen(c: Ctx, screen: ScreenDef, label: (content: string) => string, options?: ScreenDrawOptions): void {
  const palette = options?.palette;
  for (const element of screen.elements) {
    const { kind, content, x, y, w, h } = element;
    if (options?.inspect && kind !== 'text' && kind !== 'button') {
      box(c, x, y, w, h, kind === 'list' ? '#244450' : '#193743', '#456478', 9);
      drawLabel(c, label(content), element, 22);
      continue;
    }
    switch (kind) {
      case 'panel':
        box(c, x, y, w, h, '#193743', undefined, 12);
        break;
      case 'text': {
        const heading = content === options?.heading;
        drawLabel(c, label(content), element, heading ? 40 : 28, heading, palette?.text);
        break;
      }
      case 'button': {
        const pressed = options?.pressed;
        const scale = pressed?.content === content ? pressScale(pressed.elapsedMs) : 1;
        const width = w * scale, height = h * scale;
        const bounds = scale === 1 ? element : { x: x + (w - width) / 2, y: y + (h - height) / 2, w: width, h: height };
        box(c, bounds.x, bounds.y, bounds.w, bounds.h, palette?.button ?? '#2c4b57', palette?.buttonEdge ?? PAL.ink, 12 * scale);
        drawLabel(c, label(content), bounds, 30 * scale, true, palette?.text);
        break;
      }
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
          box(c, left, top, tileWidth, tileHeight, palette?.row ?? '#244450', palette?.rowEdge, 10);
          drawLabel(c, row, { x: left, y: top, w: tileWidth, h: tileHeight }, 26, false, palette?.text);
        }
        break;
      }
    }
  }
}

export function drawNumbers(c: Ctx, screen: ScreenDef): void {
  c.save();
  for (const [index, el] of screen.elements.entries()) {
    const x = Math.min(702, el.x + 18), y = Math.min(1262, el.y + 18);
    disc(c, x, y, 16, '#ffc564', PAL.ink, 2);
    text(c, String(index + 1), x, y, 18, PAL.ink, 'center', true);
  }
  c.restore();
}
