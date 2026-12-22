import { drawDiya } from '../render/diya.ts';
import { box, disc, line, type Ctx } from '../render/primitives.ts';
import { drawScreen } from './drawScreen.ts';
import { SCREENS } from './screens.ts';
import type { Command, Controller } from './router.ts';

export const START_SCREEN = 'tribute';
export const TRIBUTE_MS = 3000;

export function canLeave(openedAt: number, now: number): boolean {
  return Number.isFinite(openedAt) && Number.isFinite(now) && now - openedAt >= TRIBUTE_MS;
}

export function touch(openedAt: number, now: number): Command {
  return canLeave(openedAt, now) ? { kind: 'replace', id: 'title' } : { kind: 'stay' };
}

export const tributeController: Controller = {
  enter() {},
  leave() {},
  action() { return { kind: 'stay' }; },
};

const palette = {
  text: '#fff3db', button: '#142b39', buttonEdge: '#bc9e6f', row: '#24372e', rowEdge: '#54675b',
};
const quiet = { ...palette, text: '#c5d2d8' };
const gold = { ...palette, text: '#ffd597' };

export function drawTribute(c: Ctx, openedAt: number, now: number, t: (key: string) => string,
  mountain: HTMLImageElement, reduced: boolean): void {
  const elapsed = Math.max(0, (now - openedAt) / 1000);
  const screen = SCREENS.find(item => item.id === 'tribute')!;
  const lamp = screen.elements.find(e => e.kind === 'icon' && e.content.startsWith('diya'))!;
  box(c, 0, 0, 720, 1280, '#081723');
  if (mountain.naturalWidth > 0) c.drawImage(mountain, -120, 640, 960, 640);
  const horizon = c.createLinearGradient(0, 640, 0, 1280);
  horizon.addColorStop(0, '#081723');
  horizon.addColorStop(0.21, '#081723f2');
  horizon.addColorStop(0.45, '#08172344');
  horizon.addColorStop(0.76, '#06142177');
  horizon.addColorStop(1, '#040e1af7');
  c.fillStyle = horizon;
  c.fillRect(0, 640, 720, 640);
  const glow = c.createRadialGradient(360, 300, 15, 360, 300, 390);
  glow.addColorStop(0, '#ffb24f35');
  glow.addColorStop(0.4, '#cf792019');
  glow.addColorStop(1, '#87441d00');
  c.fillStyle = glow;
  c.fillRect(0, 0, 720, 690);
  for (const x of [116, 428]) line(c, x, 342, x + 176, 342, '#bc9e6f80', 1.5);
  for (const x of [292, 428]) disc(c, x, 342, 3, '#bc9e6f');
  const icons = { [lamp.content]: (ctx: Ctx) => drawDiya(ctx, lamp.x, lamp.y, lamp.w, lamp.h, reduced ? 0 : elapsed) };
  for (const element of screen.elements) {
    const key = element.content;
    if (key === 'menu.tap') {
      if (!canLeave(openedAt, now)) continue;
      box(c, 144, 1124, 432, 82, '#06141be6', '#dfb76fb0', 41);
    }
    drawScreen(c, { ...screen, elements: [element] }, t, {
      heading: 'app.tribute', icons,
      palette: key === 'menu.tap' ? gold : key === 'app.fiction' ? quiet : palette,
    });
  }
}
