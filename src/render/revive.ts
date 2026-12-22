import { fitText } from '../app/fitText.ts';
import { VIEW } from '../core/data/arsenal.ts';
import { clamp } from '../core/geom.ts';
import { NIGHT, PAPER } from './cover.ts';
import { disc, type Ctx } from './primitives.ts';

type Area = { x: number; y: number; w: number; h: number };
type Boxes = { panel: Area; title: Area; ring: Area; accept: Area; refuse: Area };
type Texts = { title: string; accept: string; refuse: string };

const font = (size: number, weight: number) =>
  `${weight} ${size}px system-ui, "Noto Sans Devanagari", "Noto Sans", sans-serif`;

function surface(c: Ctx, { x, y, w, h }: Area, top: string, bottom: string, edge: string, radius: number): void {
  const paint = c.createLinearGradient(0, y, 0, y + h);
  paint.addColorStop(0, top); paint.addColorStop(1, bottom);
  c.beginPath(); c.roundRect(x + 1, y + 1, w - 2, h - 2, radius);
  c.fillStyle = paint; c.fill(); c.strokeStyle = edge; c.lineWidth = 2; c.stroke();
}

function label(c: Ctx, { x, y, w, h }: Area, copy: string, size: number, weight: number, ink: string): void {
  const width = w - 32;
  const layout = fitText((str, px) => {
    c.font = font(px, weight);
    return c.measureText(str).width;
  }, copy, width, size);
  const fitted = Math.min(layout.size, (h - 10) / layout.lines.length / 1.25);
  c.font = font(fitted, weight);
  c.fillStyle = ink; c.textAlign = 'center'; c.textBaseline = 'middle';
  layout.lines.forEach((line, i) => {
    c.fillText(line, x + w / 2, y + h / 2 + (i - (layout.lines.length - 1) / 2) * fitted * 1.25, width);
  });
}

function countdown(c: Ctx, { x, y, w, h }: Area, fraction: number, seconds: number): void {
  const cx = x + w / 2, cy = y + h / 2, side = Math.min(w, h);
  const radius = side * .405, start = -Math.PI / 2;
  const remaining = Number.isFinite(fraction) ? clamp(fraction, 0, 1) : 0;
  disc(c, cx, cy, side * .48, '#122934', '#a58b61', 1.5);
  c.beginPath(); c.arc(cx, cy, radius, start, start + 2 * Math.PI);
  c.lineWidth = side * .059; c.strokeStyle = '#4a5d65'; c.stroke();
  if (remaining > 0) {
    const gold = c.createLinearGradient(0, y, 0, y + h);
    gold.addColorStop(0, '#f4d697'); gold.addColorStop(1, '#b88a50');
    c.beginPath(); c.arc(cx, cy, radius, start, start + remaining * 2 * Math.PI);
    c.strokeStyle = gold; c.lineCap = 'round'; c.stroke();
  }
  const wholeSeconds = Number.isFinite(seconds) ? Math.max(0, Math.ceil(seconds)) : 0;
  c.font = font(side * .45, 700);
  c.fillStyle = '#f3d296'; c.textAlign = 'center'; c.textBaseline = 'middle';
  c.fillText(String(wholeSeconds), cx, cy, side * .62);
}

export function drawRevive(c: Ctx, boxes: Boxes, fraction: number, seconds: number, texts: Texts): void {
  c.save();
  c.fillStyle = '#06131dc9'; c.fillRect(0, 0, VIEW.w, VIEW.h);
  surface(c, boxes.panel, '#273f4a', NIGHT, '#b3986a', 17);
  const { x, y, w, h } = boxes.panel;
  c.beginPath(); c.roundRect(x + 7, y + 7, w - 14, h - 14, 12);
  c.strokeStyle = '#bdad834d'; c.lineWidth = 1; c.stroke();

  label(c, boxes.title, texts.title, 38, 700, PAPER);
  surface(c, boxes.accept, '#e2c38a', '#c9a66f', '#f1d69e', 13);
  label(c, boxes.accept, texts.accept, 34, 700, '#13242d');
  surface(c, boxes.refuse, '#28424f', '#1a313f', '#8a9d9f', 11);
  label(c, boxes.refuse, texts.refuse, 29, 650, PAPER);
  countdown(c, boxes.ring, fraction, seconds);
  c.restore();
}
