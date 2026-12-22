import type { Net } from '../platform/net.ts';
import { formatNumber } from '../render/comfort.ts';
import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { box, text, type Ctx } from '../render/primitives.ts';
import { homeBar } from '../render/home.ts';
import { settingsBackdrop } from '../render/settings.ts';
import { claim, claimToday, type DailyClaim, coinsForDay, DAILY_COINS, statusFor, type DailyStatus } from './daily.ts';
import { drawScreen } from './drawScreen.ts';
import type { Controller } from './router.ts';
import type { Save, WriteResult } from './save.ts';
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
const collect = screen?.elements.find(item => item.content === 'daily.collect');
if (!screen || !list || !collect) throw new Error('Missing the daily reward layout');
const boxes = dailyBoxes(list);
const layout = { ...screen, elements: screen.elements.filter(item => item !== collect) };
const collectLayout = { ...screen, elements: [collect] };
const palette = { text: PAPER, button: NIGHT, buttonEdge: '#c19d68', row: NIGHT, rowEdge: '#4f6f80' };
const disabledPalette = { ...palette, button: '#1b2d37', buttonEdge: '#4b6674' };

type Label = (key: string) => string;
type DailyViewOptions = { backdrop?: HTMLImageElement; reducedMotion?: boolean; busy?: boolean };
type DailyButton = { label: 'daily.collect' | 'daily.done' | 'daily.clock'; enabled: boolean };

export function buttonFor(status: DailyStatus, busy: boolean): DailyButton {
  switch (status.kind) {
    case 'ready': return { label: 'daily.collect', enabled: !busy };
    case 'claimed': return { label: 'daily.done', enabled: false };
    case 'clockBack': return { label: 'daily.clock', enabled: false };
  }
}

export function dailyPulse(nowMs: number): number {
  if (!Number.isFinite(nowMs)) return 1;
  return 1 + 0.03 * (1 - Math.cos(nowMs % 1000 * Math.PI / 500));
}

function drawDay(c: Ctx, { x, y, w, h }: Box, day: number, claimed: boolean, save: Save, t: Label, ready = false): void {
  const { numbers } = save.comfort;
  const center = x + w / 2;
  const edge = ready ? GOLD : claimed ? '#6d937c' : '#4f6f80';
  box(c, x, y, w, h, claimed ? '#1b3b39' : '#152d3d', edge, 12);
  text(c, `${t('daily.day')} ${formatNumber(day, numbers)}`, center, y + h * .31, 27, PAPER, 'center', true);
  const coins = formatNumber(coinsForDay(day), numbers);
  text(c, `${coins} ${t('reward.coins')}`, center, y + h * .66, 27, GOLD, 'center', true);
  if (claimed) text(c, '✓', x + w - 26, y + 25, 24, '#bce2bf');
}

export function drawDailyScreen(c: Ctx, save: Save, today: string, t: Label, nowMs = 0,
  { backdrop, reducedMotion = false, busy = false }: DailyViewOptions = {},
): void {
  const status = statusFor(save.daily, today);
  const claimed = status.kind === 'ready' ? status.day - 1
    : status.kind === 'claimed' ? status.day : save.daily.streakDay;
  const ready = status.kind === 'ready' ? status.day : 0;
  settingsBackdrop(c, backdrop);
  drawScreen(c, layout, t, { heading: 'menu.daily', palette });
  const button = buttonFor(status, busy);
  drawScreen(c, collectLayout, () => busy ? '…' : t(button.label), { palette: button.enabled ? palette : disabledPalette });
  for (const [index, bounds] of boxes.entries()) {
    if (index + 1 !== ready) drawDay(c, bounds, index + 1, index < claimed, save, t);
  }

  const balance = formatNumber(save.coins, save.comfort.numbers);
  homeBar(c, { x: 162, y: 1024, w: 396, h: 68 }, 'coins', t('reward.coins') + ' ' + balance, 0);
  const active = boxes[ready - 1];
  if (!active) return;
  const scale = reducedMotion ? 1 : dailyPulse(nowMs);
  const x = active.x + active.w / 2, y = active.y + active.h / 2;
  c.save();
  c.translate(x, y);
  c.scale(scale, scale);
  c.translate(-x, -y);
  drawDay(c, active, ready, false, save, t, true);
  c.restore();
}

export type DailyControllerOptions = {
  getSave(): Save;
  today(): string;
  t: Label;
  /** Publishes the new save only after persisting it successfully. */
  write(next: Save, today: string, before: Save, paid: boolean): WriteResult;
  net?: Pick<Net, 'claimDaily'>;
  routeSound(name: 'coin'): void;
  invalidate(): void;
  backdrop?: HTMLImageElement;
  reducedMotion?(): boolean;
};

export function createDailyController({
  getSave, today, t, write, net, routeSound, invalidate, backdrop, reducedMotion,
}: DailyControllerOptions): Controller {
  let busy = false;
  let failed = false;
  const stay = { kind: 'stay' } as const;
  function commit(result: DailyClaim, before: Save, day: string) {
    const paid = result.kind === 'paid';
    // The server can confirm a claim made on another device. Persist that
    // day too, with no new coins, medal check, or sound.
    if (!paid && result.save.daily.lastDay === before.daily.lastDay) return;
    failed = write(result.save, day, before, paid).kind !== 'ok';
    if (paid && !failed) routeSound('coin');
  }
  async function request(before: Save, day: string) {
    try {
      const result = net ? await claimToday(before, day, net) : claim(before, day);
      commit(result, before, day);
    } catch {
      failed = true;
    } finally {
      busy = false;
      invalidate();
    }
  }
  return {
    enter() { failed = false; invalidate(); },
    leave() {},
    action(content) {
      if (busy) return stay;
      if (content === 'menu.back') return { kind: 'pop' };
      if (content !== 'daily.collect') return stay;
      const day = today(), live = getSave();
      if (statusFor(live.daily, day).kind !== 'ready') return stay;
      busy = true;
      failed = false;
      invalidate();
      void request({ ...live, daily: { ...live.daily }, medals: { ...live.medals } }, day);
      return stay;
    },
    draw(c, nowMs) {
      const save = getSave();
      const day = today();
      const reduced = reducedMotion?.() ?? false;
      drawDailyScreen(c, save, day, t, nowMs, {
        busy, reducedMotion: reduced, ...(backdrop && { backdrop }),
      });
      if (failed) {
        box(c, 34, 1105, 652, 68, '#111f2afa', '#bd8366', 9);
        c.font = '700 26px system-ui, "Noto Sans Devanagari", sans-serif';
        c.fillStyle = '#ffdab8';
        c.textAlign = 'center';
        c.textBaseline = 'middle';
        c.fillText(t('save.unavailable'), 360, 1139, 622);
      }
      if (!busy && !reduced && statusFor(save.daily, day).kind === 'ready') invalidate();
    },
  };
}
