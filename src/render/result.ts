import { formatCoins } from '../app/economy.ts';
import type { endlessResult } from '../app/endless.ts';
import { clockText } from '../app/format.ts';
import { starPop } from './anim.ts';
import { GOLD, NIGHT, PAPER } from './cover.ts';
import { drawLocation } from './missions.ts';
import { box, disc, line, PAL, text, type Ctx } from './primitives.ts';

type Area = { x: number; y: number; w: number; h: number };
type Damage = { title: string; rows: readonly Row[] };
type Row = { label: string; value: string; marker?: string | undefined };

const divider = '#a4b6b947';
const end = '#0b1c28f5';
const fontFamily = 'system-ui, "Noto Sans Devanagari", "Noto Sans", "Inter", sans-serif';

function star(c: Ctx, x: number, y: number, r: number, filled: boolean): void {
  const points = Array.from({ length: 10 }, (_, i) => {
    const radius = i % 2 ? r * .46 : r;
    const angle = i * Math.PI / 5 - Math.PI / 2;
    return { x: x + Math.cos(angle) * radius, y: y + Math.sin(angle) * radius };
  });
  c.beginPath();
  for (const point of points) c.lineTo(point.x, point.y);
  c.closePath();
  if (filled) {
    const gold = c.createLinearGradient(x - r * .55, y - r, x + r * .45, y + r);
    gold.addColorStop(0, '#fff4bd');
    gold.addColorStop(.38, '#ffd77a');
    gold.addColorStop(.72, PAL.josh);
    gold.addColorStop(1, '#a76727');
    c.fillStyle = gold; c.fill();
  }
  c.lineWidth = Math.max(1.2, r * .049);
  c.strokeStyle = filled ? '#ffe5a7' : '#a89773';
  c.lineJoin = 'round'; c.stroke();

  if (!filled) return;
  // Alternating faces meet at the raised centre, suggesting a stamped star.
  for (let i = 0; i < points.length; i++) {
    const a = points[i]!, b = points[(i + 1) % points.length]!;
    c.beginPath(); c.moveTo(x, y); c.lineTo(a.x, a.y); c.lineTo(b.x, b.y); c.closePath();
    c.fillStyle = i % 2 ? '#fff8cf35' : '#64350e35'; c.fill();
  }
}

export function drawStars(c: Ctx, { x, y, w, h }: Area, filled: number, elapsed = Infinity): void {
  const column = w / 3;
  const radius = Math.min(column * .39, h * .42);
  c.save();
  for (let i = 0; i < 3; i++) {
    const earned = i < filled;
    const scale = earned ? starPop(elapsed, i) : 1;
    if (scale > 0) star(c, x + (i + .5) * column, y + h * .52, radius * scale, earned);
  }
  c.restore();
}

function panel(c: Ctx, { x, y, w, h }: Area, top: string, edge: string): void {
  const shade = c.createLinearGradient(0, y, 0, y + h);
  shade.addColorStop(0, top); shade.addColorStop(1, end);
  c.beginPath(); c.roundRect(x + 1, y + 1, w - 2, h - 2, 12);
  c.fillStyle = shade; c.fill();
  c.strokeStyle = edge; c.lineWidth = 2; c.stroke();
}

function measure(c: Ctx, str: string, size: number, bold: boolean): number {
  c.font = `${bold ? '700' : '500'} ${size}px ${fontFamily}`;
  return c.measureText(str).width;
}

function fit(c: Ctx, value: string, x: number, y: number, width: number, size: number, color: string,
  align: CanvasTextAlign = 'left', bold = false): void {
  const scale = Math.min(1, width / (measure(c, value, size, bold) || 1));
  text(c, value, x, y, size * scale, color, align, bold);
}

export function drawStatRows(c: Ctx, area: Area, rows: readonly Row[], damage?: Damage): void {
  if (!rows.length) return;
  const { x, y, w, h } = area;
  const left = x + 24, right = x + w - 24;
  const step = Math.min(50, h / rows.length);
  const top = y + (h - step * rows.length) / 2;
  c.save();
  panel(c, area, '#253946f0', '#6a7c83');
  if (damage?.rows.length) {
    const mid = x + w * .53;
    line(c, mid, y + 12, mid, y + h - 12, divider, 1.8);
    rows.forEach(({ label, value, marker }, i) => {
      const center = top + step * (i + .5);
      const span = mid - x - 32;
      if (i > 0) line(c, x + 16, center - step / 2, mid - 16, center - step / 2, divider, 1.2);
      if (marker) fit(c, marker, x + 16, center - 11, span * .62, 17, GOLD, 'left', true);
      fit(c, label, x + 16, center + (marker ? 9 : 0), span * .61, 22, '#e0e7e4');
      fit(c, value, mid - 16, center, span * .37, 24, PAPER, 'right', true);
    });
    const span = x + w - mid - 32;
    fit(c, damage.title, mid + 16, y + 21, span, 20, GOLD, 'left', true);
    damage.rows.forEach(({ label, value }, i) => {
      const center = y + 38 + (h - 43) * (i + .5) / 3;
      fit(c, label, mid + 16, center, span * .55, 21, '#e0e7e4');
      fit(c, value, x + w - 16, center, span * .43, 22, PAPER, 'right', true);
    });
    c.restore();
    return;
  }
  rows.forEach(({ label, value, marker }, i) => {
    const at = top + step * (i + .5);
    if (i > 0) line(c, left, at - step / 2, right, at - step / 2, divider, 1.2);
    const width = right - left;
    fit(c, label, left, at, width * (marker ? .23 : .57), Math.min(27, step * .6), '#e0e7e4');
    if (marker) fit(c, marker, left + width * .43, at, width * .34, 23, GOLD, 'center', true);
    fit(c, value, right, at, (right - left) * .39, Math.min(31, step * .7), PAPER, 'right', true);
  });
  c.restore();
}

export function drawCoins(c: Ctx, area: Area, label: string, amount: number): void {
  const { x, y, w, h } = area;
  const at = y + h * .43, coinX = x + 46;
  c.save();
  panel(c, area, '#49443be8', '#a8844d');
  disc(c, coinX, at + 2, 21, '#856033', '#5a442f', 2);
  disc(c, coinX, at, 20, '#e0ab54', '#f6d589', 2);
  disc(c, coinX, at, 14.5, '#dfad61', '#9e7131', 1.8);
  c.beginPath();
  c.moveTo(coinX, at - 9); c.lineTo(coinX + 6, at); c.lineTo(coinX, at + 9); c.lineTo(coinX - 6, at);
  c.closePath(); c.fillStyle = '#fff1bd'; c.fill();
  fit(c, label, x + 80, at, w * .44, 29, PAPER);
  fit(c, formatCoins(amount), x + w - 24, at, w * .34, 48, GOLD, 'right', true);
  c.restore();
}

export function drawEndlessResult(c: Ctx, view: ReturnType<typeof endlessResult>, t: (key: string) => string,
  atlas: HTMLImageElement): void {
  box(c, 0, 0, 720, 1280, NIGHT);
  if (drawLocation(c, atlas, 20, 0, 0, 720, 476)) {
    const shade = c.createLinearGradient(0, 0, 0, 476);
    shade.addColorStop(0, '#0b1d2994');
    shade.addColorStop(.5, '#0b1d29b8');
    shade.addColorStop(.96, NIGHT);
    c.fillStyle = shade;
    c.fillRect(0, 0, 720, 477);
  }
  text(c, t('menu.endless'), 360, 182, 48, PAPER, 'center', true);
  text(c, t('result.time'), 360, 322, 29, '#c8dadd', 'center', true);
  text(c, clockText(view.seconds), 360, 412, 98, GOLD, 'center', true);
  if (view.newBest) text(c, t('result.improved'), 360, 510, 28, GOLD, 'center', true);
  drawStatRows(c, { x: 70, y: 556, w: 580, h: 109 }, [
    { label: t('endless.best'), value: view.bestSeconds > 0 ? clockText(view.bestSeconds) : '–' },
  ]);
  drawCoins(c, { x: 70, y: 702, w: 580, h: 114 }, t('reward.coins'), view.coins);
}

function tipLines(c: Ctx, copy: string, width: number, size: number): string[] {
  if (measure(c, copy, size, false) <= width) return [copy];

  // Use a word break near the middle so both baselines have a similar length.
  const middle = Math.floor(copy.length / 2);
  const left = copy.lastIndexOf(' ', middle), right = copy.indexOf(' ', middle);
  const split = left < 0 ? right : right < 0 || middle - left <= right - middle ? left : right;
  return split < 0 ? [copy] : [copy.slice(0, split), copy.slice(split + 1)];
}

export function drawLost(c: Ctx, { stats, tip }: { stats: Area; tip: Area }, rows: readonly Row[], tipText: string, damage?: Damage): void {
  drawStatRows(c, stats, rows, damage);
  const copy = tipText.trim().replace(/\s+/g, ' ');
  if (!copy) return;

  const width = tip.w - 48;
  const size = Math.min(28, tip.h * .32);
  const centre = tip.x + tip.w / 2;
  c.save();
  panel(c, tip, '#213443e8', '#586c76');
  const lines = tipLines(c, copy, width, size);
  const longest = Math.max(...lines.map(value => measure(c, value, size, false)));
  const fitted = size * Math.min(1, width / longest);
  const step = tip.h * .42;
  lines.forEach((value, i) => {
    text(c, value, centre, tip.y + tip.h / 2 + (i - (lines.length - 1) / 2) * step, fitted, PAPER, 'center');
  });
  c.restore();
}
