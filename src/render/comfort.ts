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

function rgb(colour: string): readonly [number, number, number] {
  if (!/^#(?:[0-9a-f]{3}|[0-9a-f]{6})$/i.test(colour)) throw new RangeError(`Invalid hex colour ${colour}`);
  const digits = colour.slice(1);
  const full = digits.length === 3 ? [...digits].map(digit => digit + digit).join('') : digits;
  const value = Number.parseInt(full, 16);
  return [value >> 16, (value >> 8) & 255, value & 255];
}

function linear(channel: number): number {
  const component = channel / 255;
  return component <= 0.04045 ? component / 12.92 : ((component + 0.055) / 1.055) ** 2.4;
}

function luminance(colour: string): number {
  const [r, g, b] = rgb(colour);
  return 0.2126 * linear(r) + 0.7152 * linear(g) + 0.0722 * linear(b);
}

/** WCAG relative luminance contrast between two opaque, sRGB hex colours. */
export function contrast(front: string, back: string): number {
  const a = luminance(front), b = luminance(back);
  return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
}

/** Composite a translucent sRGB hex colour onto an opaque background. */
export function blend(colour: string, alpha: number, under: string): string {
  if (!Number.isFinite(alpha)) throw new RangeError('Colour opacity must be finite');
  const opacity = Math.max(0, Math.min(1, alpha));
  const [r, g, b] = rgb(colour);
  const [ur, ug, ub] = rgb(under);
  const encoded = (front: number, back: number) =>
    Math.round(front * opacity + back * (1 - opacity)).toString(16).padStart(2, '0');
  return `#${encoded(r, ur)}${encoded(g, ug)}${encoded(b, ub)}`;
}
