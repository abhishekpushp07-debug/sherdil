import { VIEW } from '../core/data/arsenal.ts';

export type Comfort = {
  lessShake: boolean;
  bigText: boolean;
  leftPause: boolean;
  holdSkip: 'short' | 'normal' | 'long';
  numbers: 'latin' | 'hindi';
};

export const DEFAULT_COMFORT: Readonly<Comfort> = Object.freeze({
  lessShake: false,
  bigText: false,
  leftPause: false,
  holdSkip: 'normal',
  numbers: 'latin',
});

export function shakeOffset(shake: number, less: boolean): number {
  return less ? 0 : shake;
}

export function hudSize(base: number, big: boolean): number {
  return big ? Math.round(base * 1.15) : base;
}

export function mirrorX(x: number, width: number, on: boolean): number {
  return on ? VIEW.w - x - width : x;
}

const rightPause = {
  pause: { x: 604, y: 8, w: 102, h: 90 },
  timers: { x: 491, y: 179, w: 218, h: 50 },
} as const;
const leftPause = {
  pause: { ...rightPause.pause, x: mirrorX(rightPause.pause.x, rightPause.pause.w, true) },
  timers: { ...rightPause.timers, x: mirrorX(rightPause.timers.x, rightPause.timers.w, true) },
} as const;

export function pauseBoxes(left: boolean) {
  return left ? leftPause : rightPause;
}
