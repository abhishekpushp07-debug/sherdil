import { formatNumber } from '../render/comfort.ts';
import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { box, text, type Ctx } from '../render/primitives.ts';
import { settingsBackdrop } from '../render/settings.ts';
import { coinsForDay, DAILY_COINS, statusFor } from './daily.ts';
import { drawScreen } from './drawScreen.ts';
import type { Save } from './save.ts';
import { SCREENS, type Box } from './screens.ts';

export function dailyBoxes({ x, y, w, h }: Box): Box[] {
  if (![x, y, w, h].every(Number.isFinite) || w <= 0 || h <= 0) return [];
  const gap = Math.min(16, w / 5, h / 5);
  const width = (w - 2 * gap) / 3;
  const height = (h - 2 * gap) / 3;
  return DAILY_COINS.map((_, index) => index === 6
    ? { x, y: y + 2 * (height + gap), w, h: height }
    : { x: x + index % 3 * (width + gap), y: y + Math.floor(index / 3) * (height + gap), w: width, h: height });
}

const screen = SCREENS.find(item => item.id === 'daily');
const list = screen?.elements.find(item => item.kind === 'list');
if (!screen || !list) throw new Error('Missing the daily reward layout');
const boxes = dailyBoxes(list);

type Label = (key: string) => string;
type DailyViewOptions = { backdrop?: HTMLImageElement };

function drawDay(c: Ctx, { x, y, w, h }: Box, day: number, claimed: boolean, save: Save, t: Label): void {
  const { numbers } = save.comfort;
  const center = x + w / 2;
  box(c, x, y, w, h, claimed ? '#1b3b39' : '#152d3d', claimed ? '#6d937c' : '#4f6f80', 12);
  text(c, `${t('daily.day')} ${formatNumber(day, numbers)}`, center, y + h * .31, 27, PAPER, 'center', true);
  const coins = formatNumber(coinsForDay(day), numbers);
  text(c, `${coins} ${t('reward.coins')}`, center, y + h * .66, 27, GOLD, 'center', true);
  if (claimed) text(c, '✓', x + w - 26, y + 25, 24, '#bce2bf');
}

export function drawDailyScreen(c: Ctx, save: Save, today: string, t: Label, { backdrop }: DailyViewOptions = {}): void {
  const status = statusFor(save.daily, today);
  const claimed = status.kind === 'ready' ? status.day - 1
    : status.kind === 'claimed' ? status.day : save.daily.streakDay;
  settingsBackdrop(c, backdrop);
  drawScreen(c, screen!, t, {
    heading: 'menu.daily',
    palette: { text: PAPER, button: NIGHT, buttonEdge: '#c19d68', row: NIGHT, rowEdge: '#4f6f80' },
  });
  for (const [index, bounds] of boxes.entries()) {
    drawDay(c, bounds, index + 1, index < claimed, save, t);
  }
}
