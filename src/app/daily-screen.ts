import { DAILY_COINS } from './daily.ts';
import type { Box } from './screens.ts';

export function dailyBoxes({ x, y, w, h }: Box): Box[] {
  if (![x, y, w, h].every(Number.isFinite) || w <= 0 || h <= 0) return [];
  const gap = Math.min(16, w / 5, h / 5);
  const width = (w - 2 * gap) / 3;
  const height = (h - 2 * gap) / 3;
  return DAILY_COINS.map((_, index) => index === 6
    ? { x, y: y + 2 * (height + gap), w, h: height }
    : { x: x + index % 3 * (width + gap), y: y + Math.floor(index / 3) * (height + gap), w: width, h: height });
}
