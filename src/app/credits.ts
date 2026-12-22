import { drawDiya } from '../render/diya.ts';
import { VIEW } from '../core/data/arsenal.ts';
import { box, disc, line } from '../render/primitives.ts';
import { drawScreen, type ScreenDrawOptions } from './drawScreen.ts';
import type { Controller } from './router.ts';
import { SCREENS } from './screens.ts';

type CreditsOptions = {
  t(key: string): string;
  getPressed?(nowMs: number): ScreenDrawOptions['pressed'];
  getSave?(): { readonly seen: readonly string[] };
};

const palette = {
  text: '#fff2d8', button: '#293a2e', buttonEdge: '#a98b58', row: '#24372d', rowEdge: '#535f4a',
};
const saffron = '#e5b46e';
const signaturePalette = { ...palette, text: saffron };
const replayKey = 'story.replay';

export function createCreditsController({ t, getPressed, getSave }: CreditsOptions): Controller {
  const screen = SCREENS.find(({ id }) => id === 'credits');
  if (!screen) throw new Error('Missing credits screen in design/screens.json');
  const body = { ...screen, elements: screen.elements.filter(({ content }) => content !== 'credits.respect') };
  const withoutReplay = { ...body, elements: body.elements.filter(({ content }) => content !== replayKey) };
  const signature = { ...screen, elements: screen.elements.filter(({ content }) => content === 'credits.respect') };
  const canReplay = () => getSave?.().seen.includes('story.intro') ?? false;

  return {
    enter() {},
    leave() {},
    action(content) {
      if (content === 'menu.back') return { kind: 'pop' };
      if (content === replayKey && canReplay()) return { kind: 'push', id: 'story' };
      return { kind: 'stay' };
    },
    draw(c, nowMs) {
      c.save();
      const background = c.createLinearGradient(0, 0, 0, VIEW.h);
      background.addColorStop(0, '#20332a');
      background.addColorStop(0.55, '#13251d');
      background.addColorStop(1, '#0b1813');
      c.fillStyle = background;
      c.fillRect(0, 0, VIEW.w, VIEW.h);

      const glow = c.createRadialGradient(360, 219, 12, 360, 219, 288);
      glow.addColorStop(0, '#edb36b29');
      glow.addColorStop(1, '#edb36b00');
      c.fillStyle = glow;
      c.fillRect(32, 66, 656, 448);
      box(c, 32, 66, 656, 980, 'transparent', '#7d67465c', 23);
      line(c, 255, 306, 344, 306, '#ae8e5b', 1.5);
      disc(c, 360, 306, 3.4, saffron);
      line(c, 376, 306, 465, 306, '#ae8e5b', 1.5);
      line(c, 157, 578, 563, 578, '#66583c', 1.2);
      line(c, 302, 767, 418, 767, '#9f8357', 1.4);

      const pressed = getPressed?.(nowMs);
      drawScreen(c, canReplay() ? body : withoutReplay, t, {
        heading: 'app.tribute', palette, ...(pressed && { pressed }),
        icons: { diya: (ctx, a) => drawDiya(ctx, a.x, a.y, a.w, a.h, nowMs / 1000) },
      });
      drawScreen(c, signature, t, { palette: signaturePalette });
      c.restore();
    },
  };
}
