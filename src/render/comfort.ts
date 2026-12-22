import { VIEW } from '../core/data/arsenal.ts';
import { PAPER } from './cover.ts';
import { AMBER, MUTED, PANEL } from './field-ink.ts';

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

export function blinkOn(seconds: number): boolean {
  return Math.max(0, seconds) % 0.5 < 0.25;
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

const snow = '#ffffff';
const scrimInk = '#101a17';
export const HUD_SCRIM_HEIGHT = 183;
export const HUD_SCRIM_STOPS = ([[0, 0xf5], [0.57, 0xeb], [0.86, 0xdf], [1, 0]] as const)
  .map(([at, byte]) => ({ at, alpha: byte / 255, colour: `${scrimInk}${byte.toString(16).padStart(2, '0')}` }));

function headerBackground(y: number): string {
  const at = y / HUD_SCRIM_HEIGHT;
  for (let i = 1; i < HUD_SCRIM_STOPS.length; i++) {
    const right = HUD_SCRIM_STOPS[i]!;
    if (at > right.at) continue;
    const left = HUD_SCRIM_STOPS[i - 1]!;
    const share = (at - left.at) / (right.at - left.at);
    return blend(scrimInk, left.alpha + share * (right.alpha - left.alpha), snow);
  }
  return snow;
}

// Use the bottom of each label band and white snow to audit the lightest plausible backdrop.
const vitals = headerBackground(98);
const objective = headerBackground(157);
const urgent = blend('#743b32', 0xa6 / 255, objective);
const panel = blend(PANEL.slice(0, 7), Number.parseInt(PANEL.slice(7), 16) / 255, snow);

export const HUD_PAIRS = [
  { label: 'Header numbers', front: PAPER, back: vitals },
  { label: 'Header captions', front: MUTED, back: vitals },
  { label: 'Player level', front: AMBER, back: vitals },
  { label: 'Critical health', front: '#ff9b87', back: vitals },
  { label: 'Objective title', front: PAPER, back: objective },
  { label: 'Objective detail', front: AMBER, back: objective },
  { label: 'Urgent objective title', front: PAPER, back: urgent },
  { label: 'Urgent objective detail', front: '#ffb59e', back: urgent },
  { label: 'Shielded Commander', front: '#b7d7e9', back: panel },
  { label: 'Radio, rifle and power labels', front: PAPER, back: panel },
  { label: 'Radio tag', front: AMBER, back: panel },
  { label: 'Gussa timer', front: '#ffab75', back: '#101a17' },
  { label: 'Goli timer', front: AMBER, back: '#101a17' },
  { label: 'Roshni timer', front: PAPER, back: '#101a17' },
  { label: 'Tiranga timer', front: '#54bc74', back: '#101a17' },
  { label: 'Rifle level', front: AMBER, back: '#27372c' },
] as const;

export function skipSeconds(choice: Comfort['holdSkip']): number {
  switch (choice) {
    case 'short': return 0.5;
    case 'normal': return 1;
    case 'long': return 2;
  }
}

export function skipProgress(heldSeconds: number, choice: Comfort['holdSkip']): number {
  return heldSeconds > 0 ? Math.min(1, heldSeconds / skipSeconds(choice)) : 0;
}

const HINDI_DIGITS = '०१२३४५६७८९';

export function formatNumber(value: number | string, style: Comfort['numbers']): string {
  let text = String(value);
  const parts = /^([+-]?)([0-9]{4,})(\.[0-9]+)?$/.exec(text);
  if (parts) {
    const [, sign, digits, fraction = ''] = parts;
    const leading = digits!.slice(0, -3).replace(/\B(?=(?:[0-9]{2})+$)/g, ',');
    text = `${sign}${leading},${digits!.slice(-3)}${fraction}`;
  }
  return style === 'hindi' ? text.replace(/[0-9]/g, digit => HINDI_DIGITS[Number(digit)]!) : text;
}
