import { box, PAL, text, type Ctx } from '../render/primitives.ts';

export type Meter = {
  readonly start: number | null;
  readonly frames: number;
  readonly fps: number;
};

export function meterNew(): Meter {
  return { start: null, frames: 0, fps: 0 };
}

export function meterFrame(meter: Meter, nowMs: number): Meter {
  if (meter.start === null) return { ...meter, start: nowMs };
  const elapsed = nowMs - meter.start;
  const frames = meter.frames + 1;
  if (elapsed < 1000) return { ...meter, frames };
  return { start: nowMs, frames: 0, fps: Math.round(frames * 1000 / elapsed) };
}

export function drawMeter(ctx: Ctx, meter: Meter): void {
  ctx.save();
  ctx.globalAlpha = 0.5;
  box(ctx, 8, 1180, 90, 26, PAL.ink);
  text(ctx, `${meter.fps} fps`, 14, 1193, 16, PAL.white);
  ctx.restore();
}

export function speedForKey(key: string): number | null {
  switch (key) {
    case '-': return 0.25;
    case '=': return 4;
    case '0': return 1;
    default: return null;
  }
}
