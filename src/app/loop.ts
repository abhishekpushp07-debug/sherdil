import { DT } from '../core/data/arsenal.ts';

const TICK_EPSILON = 1e-9;
export const MAX_BANK = 0.1;

/** Fixed-step timing state, with a bank in seconds and a frame timestamp in milliseconds. */
export type Loop = {
  readonly bank: number;
  readonly last: number | null;
  readonly paused: boolean;
  readonly speed: number;
};

export function loopNew(): Loop {
  return { bank: 0, last: null, paused: false, speed: 1 };
}

// Render interpolation is off. Drawing the latest completed tick keeps rendering simple.
export function loopFrame(loop: Loop, nowMs: number, scale: 1 | 0.5 = 1): { loop: Loop; ticks: number } {
  if (loop.last === null || loop.paused) return { loop: { ...loop, last: nowMs }, ticks: 0 };
  const last = Math.max(nowMs, loop.last);
  const elapsed = (last - loop.last) / 1000;
  const bank = Math.min(MAX_BANK, loop.bank + elapsed * scale * loop.speed);
  const ticks = Math.floor((bank + TICK_EPSILON) / DT);
  return { loop: { ...loop, last, bank: Math.max(0, bank - ticks * DT) }, ticks };
}

export function loopPause(loop: Loop): Loop {
  return loop.paused ? loop : { ...loop, paused: true };
}

export function loopResume(loop: Loop): Loop {
  return loop.paused ? { ...loop, paused: false, last: null } : loop;
}

export function loopSpeed(loop: Loop, speed: number): Loop {
  if (!Number.isFinite(speed) || speed < 0 || speed === loop.speed) return loop;
  return { ...loop, speed };
}
