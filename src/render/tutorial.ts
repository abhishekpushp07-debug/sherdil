import { fitText } from '../app/fitText.ts';
import { PAPER } from './cover.ts';
import { line, type Ctx } from './primitives.ts';

type Area = { x: number; y: number; w: number; h: number };

const captionFont = (size: number) => `600 ${size}px system-ui, "Noto Sans Devanagari", sans-serif`;

export function drawPrompt(c: Ctx, { x, y, w, h }: Area, copy: string): void {
  const width = w - 50;
  if (!copy.trim() || width <= 0 || h <= 0) return;

  c.save();
  const shade = c.createLinearGradient(0, y, 0, y + h);
  shade.addColorStop(0, '#233b46f8'); shade.addColorStop(1, '#0c202ceb');
  c.beginPath(); c.roundRect(x + 1, y + 1, w - 2, h - 2, 13);
  c.fillStyle = shade; c.fill();
  c.strokeStyle = '#a89165'; c.lineWidth = 2; c.stroke();
  const mid = y + h / 2;
  line(c, x + 12, mid - 12, x + 12, mid + 12, '#dfb577', 2);

  const measure = (str: string, size: number) => {
    c.font = captionFont(size);
    return c.measureText(str).width;
  };
  let size = Math.min(31, h * .33);
  let fitted = fitText(measure, copy, width, size);
  while (fitted.lines.length > 2 && size > 18) {
    size *= .85;
    fitted = fitText(measure, copy, width, size);
  }
  const lines = fitted.lines.length > 2 ? [copy] : fitted.lines;
  const gap = fitted.size * 1.28;
  c.font = captionFont(fitted.size); c.textAlign = 'center'; c.textBaseline = 'middle'; c.fillStyle = PAPER;
  lines.forEach((str, i) => c.fillText(str, x + w / 2, mid + (i - (lines.length - 1) / 2) * gap, width));
  c.restore();
}

/** Point toward the middle card. The clock is in seconds. */
export function drawArrow(c: Ctx, card: Area, time: number): void {
  const right = Math.min(60, card.x) - 6;
  const left = Math.max(6, right - 38);
  if (right - left < 14) return;
  const clock = Number.isFinite(time) ? time : 0;
  const bounce = (Math.cos(clock * 2 * Math.PI / 1.4) - 1) * 5;
  const y = card.y + card.h / 2 + bounce;
  const head = right - Math.min(18, (right - left) / 2);

  c.save();
  c.beginPath();
  c.moveTo(left, y - 5); c.lineTo(head, y - 5); c.lineTo(head, y - 14);
  c.lineTo(right, y); c.lineTo(head, y + 14); c.lineTo(head, y + 5);
  c.lineTo(left, y + 5); c.closePath();
  const brass = c.createLinearGradient(0, y - 14, 0, y + 14);
  brass.addColorStop(0, '#ffe6ac'); brass.addColorStop(1, '#c69550');
  c.strokeStyle = '#091b27'; c.lineWidth = 3; c.lineJoin = 'round'; c.stroke();
  c.fillStyle = brass; c.fill();
  c.restore();
}
