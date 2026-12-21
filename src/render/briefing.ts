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
