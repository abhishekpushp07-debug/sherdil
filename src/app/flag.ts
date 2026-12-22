import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { drawScreen } from './drawScreen.ts';
import { SCREENS } from './screens.ts';
import { drawFlagScene, type PeakView, type RidgeArt } from '../render/flag.ts';
import { box, line, text, type Ctx } from '../render/primitives.ts';
import { canSkip, flagPose, toneDue } from './endings.ts';

const layout = SCREENS.find(s => s.id === 'flag')!;
const caption = { ...layout, elements: layout.elements.filter(e => e.content === 'story.end1') };

type Options = {
  t?: (key: string) => string;
  art?: () => RidgeArt;
  live?: PeakView;
  reduced?: () => boolean;
  leave?: () => void;
};

export function createFlag(play: (name: 'tiranga') => void, options: Options = {}) {
  let elapsed = 0;
  let previous: number | undefined;
  let art: RidgeArt | undefined;
  function update(deltaSeconds: number): void {
    if (!Number.isFinite(deltaSeconds) || deltaSeconds <= 0) return;
    const before = elapsed;
    elapsed = Math.min(8, elapsed + deltaSeconds);
    if (toneDue(before, elapsed)) play('tiranga');
  }
  return {
    enter() {
      elapsed = 0;
      previous = undefined;
      art ??= options.art?.();
    },
    leave() {
      options.leave?.();
      previous = undefined;
    },
    resume() { previous = undefined; },
    update,
    draw(c: Ctx, now: number) {
      if (previous !== undefined) update((now - previous) / 1000);
      previous = now;
      const atRest = flagPose(elapsed).done || !!options.reduced?.();
      drawFlagScene(c, atRest ? 8 : elapsed, art, options.live);
      line(c, 40, 921, 680, 921, GOLD, 2);
      if (!options.t) return;
      text(c, options.t('m10.name'), 360, 81, 34, PAPER, 'center', true);
      line(c, 65, 81, 211, 81, '#a48c63', 1.5);
      line(c, 509, 81, 655, 81, '#a48c63', 1.5);
      if (atRest) drawScreen(c, caption, options.t, { heading: 'story.end1' });
      if (!canSkip(elapsed)) return;
      const label = options.t(atRest ? 'story.next' : 'menu.skip');
      if (atRest) box(c, 193, 1134, 334, 88, GOLD, undefined, 13);
      text(c, label, 360, 1178, atRest ? 31 : 26, atRest ? NIGHT : PAPER, 'center', true);
    },
    action() { return { kind: 'stay' } as const; },
    tap() { return canSkip(elapsed); },
    get done() { return flagPose(elapsed).done; },
  };
}
