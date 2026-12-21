import { GOLD, PAPER } from './cover.ts';
import { box, line, text, type Ctx } from './draw.ts';

export function drawConditions(c: Ctx, conditions: readonly string[]): void {
  const endless = conditions.length === 1;
  const y = endless ? 821 : 756;
  box(c, 36, y, 648, conditions.length * 62 + 18, '#163140', '#2a4c5d', 14);
  conditions.forEach((label, i) => {
    const mid = y + 40 + i * 62;
    if (i > 0) line(c, 58, mid - 31, 662, mid - 31, '#2a4c5d', 1);
    text(c, endless ? '∞' : '★', 84, mid, 32, GOLD, 'center', true);
    text(c, label, 130, mid, 26, PAPER, 'left', true);
  });
}

export function drawIntel(c: Ctx, label: string, goal: string[], warning: string, hazards: string[]): void {
  text(c, label, 344, 375, 24, GOLD, 'left', true);
  for (const [index, note] of goal.entries()) {
    text(c, note, 344, 426 + index * 40, 26, PAPER);
  }
  if (hazards.length) {
    text(c, warning, 344, 534, 24, '#ffa689', 'left', true);
    hazards.forEach((hazard, i) => text(c, hazard, 344, 582 + i * 40, 25, PAPER));
  }
}
