import { drawFlagScene, type PeakView, type RidgeArt } from '../render/flag.ts';
import { type Ctx } from '../render/primitives.ts';
import { canSkip, flagPose, toneDue } from './endings.ts';

type Options = {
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
      drawFlagScene(c, options.reduced?.() ? 8 : elapsed, art, options.live);
    },
    action() { return { kind: 'stay' } as const; },
    tap() { return canSkip(elapsed); },
    get done() { return flagPose(elapsed).done; },
  };
}
