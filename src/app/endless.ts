import { VIEW } from '../core/data/arsenal.ts';
import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { box, line, text, type Ctx } from '../render/primitives.ts';
import { drawScreen } from './drawScreen.ts';
import { clockText, numberText } from './format.ts';
import { endlessOpen } from './progress.ts';
import type { Controller } from './router.ts';
import type { Save } from './save.ts';
import { SCREENS } from './screens.ts';

const layout = SCREENS.find(screen => screen.id === 'endless')!;
const recordPanel = layout.elements.find(element => element.kind === 'panel')!;
const labels = { ...layout, elements: layout.elements.filter(element => element.kind === 'text' || element.content === 'menu.back') };
const playButton = { ...layout, elements: layout.elements.filter(element => element.content === 'menu.play') };
const muted = '#c1d4d9';

export function lobbyView(save: Pick<Save, 'endlessBest'>, rank: number | null) {
  return {
    bestTime: Number.isFinite(save.endlessBest) && save.endlessBest > 0 ? clockText(save.endlessBest) : '–',
    rank: rank !== null && Number.isSafeInteger(rank) && rank > 0 ? numberText(rank) : '–',
  };
}

type LobbyOptions = {
  getSave(): Save;
  t(key: string): string;
  backdrop?: HTMLImageElement;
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
  shade.addColorStop(1, NIGHT);
  c.fillStyle = shade;
  c.fillRect(0, 0, VIEW.w, height);
}

export function createEndlessController({ getSave, t, backdrop }: LobbyOptions): Controller {
  return {
    enter() {},
    leave() {},
    action(content) {
      if (content === 'menu.back') return { kind: 'pop' };
      if (content === 'menu.play' && endlessOpen(getSave())) return { kind: 'push', id: 'hud' };
      return { kind: 'stay' };
    },
    draw(c) {
      const save = getSave();
      const { bestTime, rank } = lobbyView(save, null);
      const { x, y, w, h } = recordPanel;
      drawBackdrop(c, backdrop);
      box(c, x, y, w, h, '#0b1d29f0', '#77929c', 16);
      line(c, x + w / 2, y + 35, x + w / 2, y + h - 35, '#415964', 2);
      for (const [i, key] of ['endless.best', 'endless.rank'].entries()) {
        const center = x + w * (i ? 0.75 : 0.25);
        text(c, t(key), center, y + 70, 24, muted, 'center', true);
        text(c, i ? rank : bestTime, center, y + 136, 52, GOLD, 'center', true);
      }
      drawScreen(c, labels, t, { heading: 'menu.endless', palette: {
        text: PAPER, button: '#173340', buttonEdge: '#527280', row: NIGHT, rowEdge: '#527280',
      } });
      const enabled = endlessOpen(save);
      drawScreen(c, playButton, t, { palette: {
        text: enabled ? NIGHT : muted, button: enabled ? GOLD : '#293b42', buttonEdge: enabled ? '#ffe1a5' : '#527280',
        row: NIGHT, rowEdge: '#527280',
      } });
    },
  };
}
