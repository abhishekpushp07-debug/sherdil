import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { drawIcon } from '../render/icons.ts';
import { box, line, text, type Ctx } from '../render/primitives.ts';
import { cardBoxes } from './card-selection.ts';
import { cardPose, numberLine, type CardView } from './cards.ts';
import { fitText } from './fitText.ts';

type Translate = (key: string) => string;

function tagLabel(v: CardView, t: Translate): string {
  switch (v.tag.kind) {
    case 'new': return t('card.new');
    case 'level': return t('hud.level') + ' ' + v.tag.level;
    case 'heal': {
      const heal = v.numbers[0]!;
      const amount = heal.to - (heal.from ?? 0);
      return amount ? '+' + amount : t('pause.resume');
    }
  }
}

function width(c: Ctx, value: string, size: number, bold = true): number {
  c.font = `${bold ? 700 : 500} ${size}px system-ui, "Noto Sans Devanagari", "Noto Sans", "Inter", sans-serif`;
  return c.measureText(value).width;
}

function stats(c: Ctx, values: string[], y: number): void {
  const needed = values.reduce((sum, value) => sum + width(c, value, 22) + 30, -30);
  const rows = needed > 554 ? [values.slice(0, 2), values.slice(2)] : [values];
  rows.forEach((row, i) => {
    const yy = y + (rows.length === 1 ? 153 : 138 + i * 30);
    let x = 84;
    const total = row.reduce((sum, value) => sum + width(c, value, 22), 0);
    const size = Math.min(22, Math.floor((554 - 30 * (row.length - 1)) * 22 / Math.max(1, total)));
    for (const value of row) {
      if (x > 84) line(c, x - 15, yy - 9, x - 15, yy + 9, '#56717a', 2);
      text(c, value, x, yy, size, GOLD, 'left', true);
      x += width(c, value, size) + 30;
    }
  });
}

export function drawCards(c: Ctx, views: readonly CardView[], t: Translate, selected = -1, elapsedMs = 0): void {
  box(c, 0, 0, 720, 1280, 'rgba(4,15,25,.75)');
  text(c, t('card.title'), 360, 316, 44, PAPER, 'center', true);
  for (const [i, rect] of cardBoxes().entries()) {
    const v = views[i];
    if (!v) continue;
    const { x, y, w, h } = rect;
    const { scale, dy, alpha } = cardPose(elapsedMs, i, selected);
    if (!alpha) continue;
    c.save();
    if (dy) c.translate(0, dy);
    if (alpha < 1) c.globalAlpha *= alpha;
    if (scale !== 1) {
      c.translate(x + w / 2, y + h / 2);
      c.scale(scale, scale);
      c.translate(-x - w / 2, -y - h / 2);
    }
    box(c, x, y, w, h, NIGHT, selected === i ? GOLD : '#b49a6c', 14);
    drawIcon(c, v.icon, x + 16, y + 13, 94);
    const n = t(v.nameKey);
    const font = Math.min(32, Math.floor(32 * 306 / Math.max(1, width(c, n, 32))));
    text(c, n, 188, y + 35, font, PAPER, 'left', true);
    box(c, 515, y + 14, 127, 40, v.tag.kind === 'new' ? '#9e412b' : '#275d48', undefined, 7);
    text(c, tagLabel(v, t), 578, y + 35, 23, PAPER, 'center', true);
    const heal = v.tag.kind === 'heal' ? v.numbers[0] : undefined;
    const description = heal ? t(heal.from === heal.to ? 'card.full' : 'card.recover') : t(v.textKey).replace(/^[^:]+:\s*/, '');
    const body = fitText((s, px) => width(c, s, px, false), description, 452, 25);
    body.lines.forEach((s, j) => text(c, s, 188, y + (body.lines.length === 1 ? 80 : 69 + j * 26), body.size, '#c1d6df'));
    line(c, 80, y + 116, 640, y + 116, '#355161', 1.5);
    if (heal && heal.from === heal.to) stats(c, [t('card.num.heal') + ' ' + heal.to], y);
    else stats(c, v.numbers.map(row => numberLine(row, t)), y);
    c.restore();
  }
  if (views.length < 3 && views.some(v => v.icon !== 'heal')) {
    const y = cardBoxes()[views.length - 1]!.y + 248;
    text(c, t('card.unlock'), 360, y, 24, PAPER, 'center', true);
  }
}
