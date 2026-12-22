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
