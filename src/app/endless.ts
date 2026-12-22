import { boardQuery } from './records.ts';
import { systemClock } from '../platform/clock.ts';
import { VIEW } from '../core/data/arsenal.ts';
import { ENDLESS } from '../core/data/missions.ts';
import { createWorld, seconds } from '../core/sim.ts';
import type { World } from '../core/types.ts';
import type { Net } from '../platform/net.ts';
import { cardName } from '../render/collection.ts';
import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { box, line, text, type Ctx } from '../render/primitives.ts';
import { drawScreen } from './drawScreen.ts';
import { endlessTimeCoins } from './economy.ts';
import { clockText, numberText } from './format.ts';
import { endlessOpen, loadoutForSave } from './progress.ts';
import type { Controller } from './router.ts';
import type { Save } from './save.ts';
import { SCREENS } from './screens.ts';

const layout = SCREENS.find(screen => screen.id === 'endless')!;
const recordPanel = layout.elements.find(element => element.kind === 'panel')!;
const offerPanel = layout.elements.find(element => element.kind === 'list')!;
const labels = { ...layout, elements: layout.elements.filter(element => element.kind === 'text' || element.content === 'menu.back') };
const playButton = { ...layout, elements: layout.elements.filter(element => element.content === 'menu.play') };
const muted = '#c1d4d9';

export function lobbyView(save: Pick<Save, 'endlessBest'>, rank: number | null) {
  return {
    bestTime: Number.isFinite(save.endlessBest) && save.endlessBest > 0 ? clockText(save.endlessBest) : '–',
    rank: rank !== null && Number.isSafeInteger(rank) && rank > 0 ? numberText(rank) : '–',
  };
}

export function offerList(save: Pick<Save, 'stars'>): string[] {
  const { weapons, passives, saathi } = loadoutForSave(save);
  return [
    ...weapons.map(id => `card.${id}`),
    ...passives.map(id => `card.${id}`),
    ...saathi.map(id => `card.saathi.${id}`),
  ];
}

type LobbyOptions = {
  getSave(): Save;
  t(key: string): string;
  backdrop?: HTMLImageElement;
  net?: Pick<Net, 'board'>;
  invalidate?(): void;
};

function drawBackdrop(c: Ctx, image: HTMLImageElement | undefined): void {
  const height = 530;
  if (!image?.naturalWidth || !image.naturalHeight) return;
  const scale = Math.max(VIEW.w / image.naturalWidth, height / image.naturalHeight);
  const sw = VIEW.w / scale, sh = height / scale;
  c.drawImage(image, (image.naturalWidth - sw) / 2, (image.naturalHeight - sh) / 2, sw, sh, 0, 0, VIEW.w, height);
  const shade = c.createLinearGradient(0, 0, 0, height);
  shade.addColorStop(0, '#0b1d29cf');
  shade.addColorStop(0.45, '#0b1d2980');
  shade.addColorStop(0.96, NIGHT);
  c.fillStyle = shade;
  c.fillRect(0, 0, VIEW.w, height + 1);
}

function drawOffer(c: Ctx, save: Save, t: LobbyOptions['t']): number {
  const { x, y, w, h } = offerPanel;
  const items = offerList(save);
  const columns = items.length > 3 ? 2 : 1;
  const gap = 10;
  const width = (w - 48 - gap * (columns - 1)) / columns;
  const rowHeight = Math.min(56, (h - 88) / Math.ceil(items.length / columns));
  const listHeight = 88 + rowHeight * Math.ceil(items.length / columns);
  box(c, x, y, w, listHeight, '#132b38', '#3d5a65', 14);
  text(c, t('endless.offer'), x + 24, y + 38, 26, GOLD, 'left', true);
  for (const [index, key] of items.entries()) {
    const left = x + 24 + (width + gap) * (index % columns);
    const top = y + 62 + rowHeight * Math.floor(index / columns);
    box(c, left, top, width, rowHeight - 6, '#1a3947', undefined, 8);
    c.font = '500 24px system-ui, "Noto Sans Devanagari", sans-serif';
    c.fillStyle = PAPER;
    c.textBaseline = 'middle';
    c.textAlign = 'left';
    c.fillText(cardName(t(key)), left + 12, top + (rowHeight - 6) / 2, width - 24);
  }
  return y + listHeight;
}

export function createEndlessController({ getSave, t, backdrop, net, invalidate }: LobbyOptions): Controller {
  let rank: number | null = null;
  let visit = 0;
  return {
    enter() {
      rank = null;
      const entered = ++visit;
      if (net) void weeklyRank(net).then(next => {
        if (entered !== visit) return;
        rank = next;
        invalidate?.();
      });
    },
    leave() { visit++; },
    action(content) {
      if (content === 'menu.back') return { kind: 'pop' };
      if (content === 'menu.play' && endlessOpen(getSave())) return { kind: 'push', id: 'hud' };
      return { kind: 'stay' };
    },
    draw(c) {
      const save = getSave();
      const enabled = endlessOpen(save);
      const view = lobbyView(save, rank);
      const { x, y, w, h } = recordPanel;
      drawBackdrop(c, backdrop);
      box(c, x, y, w, h, '#0b1d29f0', '#77929c', 16);
      line(c, x + w / 2, y + 35, x + w / 2, y + h - 35, '#415964', 2);
      for (const [i, key] of ['endless.best', 'endless.rank'].entries()) {
        const center = x + w * (i ? 0.75 : 0.25);
        text(c, t(key), center, y + 70, 24, muted, 'center', true);
        text(c, i ? view.rank : view.bestTime, center, y + 136, 52, GOLD, 'center', true);
      }
      const offerBottom = drawOffer(c, save, t);
      text(c, t(enabled ? 'brief.endless' : 'home.endless.locked'), VIEW.w / 2,
        Math.max(730, offerBottom + 32), 25, enabled ? muted : GOLD, 'center', true);
      drawScreen(c, labels, t, { heading: 'menu.endless', palette: {
        text: PAPER, button: '#173340', buttonEdge: '#527280', row: NIGHT, rowEdge: '#527280',
      } });
      drawScreen(c, playButton, t, { palette: {
        text: enabled ? NIGHT : muted, button: enabled ? GOLD : '#293b42', buttonEdge: enabled ? '#ffe1a5' : '#527280',
        row: NIGHT, rowEdge: '#527280',
      } });
    },
  };
}

export function startEndless(save: Pick<Save, 'stars'>, seed: number) {
  return createWorld(ENDLESS, seed, loadoutForSave(save));
}

export function endlessScore(world: World): number {
  return Math.floor(seconds(world));
}

export function endlessResult(save: Pick<Save, 'endlessBest'>, seconds: number) {
  const time = Number.isFinite(seconds) ? Math.max(0, Math.floor(seconds)) : 0;
  return {
    seconds: time,
    bestSeconds: Math.max(save.endlessBest, time),
    newBest: time > save.endlessBest,
    coins: endlessTimeCoins(time),
  };
}

export async function submitEndless(net: Pick<Net, 'submitScore'>, seconds: number): Promise<void> {
  const boards = ['endless', 'endless_week'] as const;
  await Promise.allSettled(boards.map(async board => net.submitScore(board, ENDLESS.id, seconds)));
}

export async function weeklyRank(net: Pick<Net, 'board'>, today = systemClock().today()): Promise<number | null> {
  try {
    await net.board(boardQuery('endless', 'week', today));
  } catch {
    // The lobby still has the locally saved personal best.
  }
  // An anonymous public list does not identify this player.
  return null;
}

export function endlessTrack(seconds: number, bossAlive: boolean): 'ladai' | 'sarhad' | 'commander' {
  if (bossAlive) return 'commander';
  return seconds < 180 ? 'ladai' : 'sarhad';
}

export function trackChange(last: ReturnType<typeof endlessTrack> | null, seconds: number, bossAlive: boolean) {
  const next = endlessTrack(seconds, bossAlive);
  return last === next ? null : next;
}
