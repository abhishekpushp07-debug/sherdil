import { drawDiya } from '../render/diya.ts';
import { VIEW } from '../core/data/arsenal.ts';
import { box, disc, line } from '../render/primitives.ts';
import { drawScreen, type ScreenDrawOptions } from './drawScreen.ts';
import { canSkip, creditsRoll } from './endings.ts';
import type { Controller } from './router.ts';
import { SCREENS } from './screens.ts';

type CreditsOptions = {
  t(key: string): string;
  getPressed?(nowMs: number): ScreenDrawOptions['pressed'];
  getSave?(): CreditsSave;
  fromEnding?: boolean;
};

type CreditsSave = { readonly seen: readonly string[]; readonly stars?: Readonly<Record<number, number>> };

type CreditsController = Controller & {
  startRoll(): void;
  tick(seconds: number): ReturnType<typeof creditsRoll> | null;
  takeReplay(): CreditsReplay | null;
};

const palette = {
  text: '#fff2d8', button: '#293a2e', buttonEdge: '#a98b58', row: '#24372d', rowEdge: '#535f4a',
};
const saffron = '#e5b46e';
const signaturePalette = { ...palette, text: saffron };
const replays = {
  'story.replay': 'story', 'credits.replayFlag': 'flag', 'credits.replayHomecoming': 'homecoming',
} as const;
type ReplayKey = keyof typeof replays;
type CreditsReplay = typeof replays[ReplayKey];
const isReplay = (content: string): content is ReplayKey => Object.hasOwn(replays, content);

function canReplay(key: ReplayKey, save: CreditsSave | undefined): boolean {
  switch (key) {
    case 'story.replay': return save?.seen.includes('story.intro') ?? false;
    case 'credits.replayFlag': return (save?.stars?.[10] ?? 0) > 0;
    case 'credits.replayHomecoming': return (save?.stars?.[20] ?? 0) > 0;
  }
}

export function createCreditsController({ t, getPressed, getSave, fromEnding }: CreditsOptions): CreditsController {
  const screen = SCREENS.find(({ id }) => id === 'credits');
  if (!screen) throw new Error('Missing credits screen in design/screens.json');
  const body = { ...screen, elements: screen.elements.filter(({ content }) => content !== 'credits.respect') };
  const signature = { ...screen, elements: screen.elements.filter(({ content }) => content === 'credits.respect') };
  const backButton = screen.elements.find(({ content }) => content === 'menu.back')!;
  const back = { ...screen, elements: [backButton] };
  const textRows = screen.elements.filter(element => element.kind === 'text');
  const top = Math.min(...textRows.map(({ y }) => y));
  const rollRows = textRows.map(element => ({ ...element, y: element.y - top }));
  const rollBody = { ...screen, elements: rollRows.filter(({ content }) => content !== 'credits.respect') };
  const rollSignature = { ...screen, elements: rollRows.filter(({ content }) => content === 'credits.respect') };
  const contentHeight = Math.max(...rollRows.map(({ y, h }) => y + h));
  let roll: ReturnType<typeof creditsRoll> | null = null;
  let seconds = 0;
  let replay: CreditsReplay | null = null;

  function startRoll(): void {
    seconds = 0;
    roll = creditsRoll(seconds, contentHeight);
  }

  return {
    enter() {
      roll = null;
      replay = null;
      if (fromEnding) startRoll();
    },
    leave() { roll = null; },
    startRoll,
    tick(elapsed) {
      if (roll) {
        seconds = Number.isFinite(elapsed) ? Math.max(seconds, elapsed) : seconds;
        roll = creditsRoll(seconds, contentHeight);
      }
      return roll;
    },
    takeReplay() {
      const requested = replay;
      replay = null;
      return requested;
    },
    action(content) {
      if (roll) {
        if (canSkip(seconds) && (content === 'menu.back' || content === 'credits.skip')) return { kind: 'pop' };
        return { kind: 'stay' };
      }
      if (content === 'menu.back') return { kind: 'pop' };
      if (isReplay(content) && canReplay(content, getSave?.())) {
        replay = replays[content];
        return { kind: 'push', id: replay === 'flag' ? 'flag' : 'story' };
      }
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

      if (roll) {
        c.save();
        c.beginPath();
        c.rect(0, 0, VIEW.w, backButton.y - 16);
        c.clip();
        c.translate(0, roll.y);
        drawScreen(c, rollBody, t, { heading: 'app.tribute', palette });
        drawScreen(c, rollSignature, t, { palette: signaturePalette });
        c.restore();
        const pressed = getPressed?.(nowMs);
        const ready = canSkip(seconds);
        const skipPalette = ready ? palette : { ...palette, text: '#b1b4a7', buttonEdge: '#535f4a' };
        drawScreen(c, back, () => t('menu.skip'), { palette: skipPalette, ...(ready && pressed && { pressed }) });
        c.restore();
        return;
      }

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
      const save = getSave?.();
      const display = { ...body, elements: body.elements.filter(({ content }) => !isReplay(content) || canReplay(content, save)) };
      drawScreen(c, display, t, {
        heading: 'app.tribute', palette, ...(pressed && { pressed }),
        icons: { diya: (ctx, a) => drawDiya(ctx, a.x, a.y, a.w, a.h, nowMs / 1000) },
      });
      drawScreen(c, signature, t, { palette: signaturePalette });
      c.restore();
    },
  };
}
