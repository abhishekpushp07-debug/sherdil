import { clock, missionClock, objectiveClock } from './status.ts';
import { joshNeed } from '../core/data/arsenal.ts';
import { clamp } from '../core/geom.ts';
import type { Objective, World } from '../core/types.ts';
import { PAPER } from './cover.ts';
import { DEFAULT_COMFORT, formatNumber, HUD_SCRIM_HEIGHT, HUD_SCRIM_STOPS, hudSize, mirrorX, pauseBoxes, type Comfort } from './comfort.ts';
import { AMBER, EDGE, MUTED } from './field-ink.ts';
import { box, disc, line, text, type Ctx } from './primitives.ts';

type Localize = (key: string) => string;

export function healthView(hp: number, maxHp: number) {
  const value = clamp(hp, 0, maxHp);
  return { fill: maxHp > 0 ? value / maxHp : 0, low: value < maxHp * 0.3, numbers: `${Math.ceil(value)} / ${maxHp}` };
}

export function pulseAlpha(low: boolean, tick: number): number {
  return low ? 0.775 + 0.225 * Math.cos((tick % 15) * 2 * Math.PI / 15) : 1;
}

export function joshFraction(xp: number, level: number): number {
  return clamp(xp / joshNeed(level), 0, 1);
}

export function hudClock(objective: Objective, elapsed: number): string {
  return clock(objectiveClock(objective, elapsed).seconds);
}

export function killsText(n: number, t: Localize): string {
  return t('hud.kills') + ' ' + n;
}

function bar(c: Ctx, y: number, ratio: number, color: string): void {
  box(c, 20, y, 253, 10, '#bed1ba40', undefined, 3);
  const width = 253 * clamp(ratio, 0, 1);
  if (width > 0) box(c, 20, y, width, 10, color, undefined, 3);
}

function drawVitals(c: Ctx, { p, tick }: World, lang: Localize, big: boolean, style: Comfort['numbers']): void {
  const { fill, low: critical, numbers } = healthView(p.hp, p.maxHp);
  const color = critical ? '#ff9b87' : '#a6d7b7';
  // The plus turns into an exclamation mark at critical health.
  line(c, 31, 14, 31, critical ? 25 : 32, color, 6);
  if (critical) disc(c, 31, 34, 3, color);
  else line(c, 22, 23, 40, 23, color, 6);
  text(c, formatNumber(numbers, style), 54, 24, hudSize(26, big), critical ? color : PAPER, 'left', true);
  bar(c, 43, fill, color);
  if (critical) {
    c.save();
    c.globalAlpha *= pulseAlpha(critical, tick);
    box(c, 19, 42, 255, 12, 'transparent', '#ffd1bc', 4);
    c.restore();
  }

  const need = joshNeed(p.level);
  text(c, formatNumber(`${lang('hud.level')} ${p.level}`, style), 20, 71, hudSize(23, big), AMBER, 'left', true);
  text(c, formatNumber(`${clamp(Math.floor(p.xp), 0, need)} / ${need}`, style), 273, 71, hudSize(21, big), PAPER, 'right', true);
  bar(c, 88, joshFraction(p.xp, p.level), AMBER);
}

export const PAUSE_BUTTON = pauseBoxes(false).pause;

export function drawHeader(c: Ctx, w: World, lang: Localize, comfort: Readonly<Comfort> = DEFAULT_COMFORT): void {
  const { bigText, leftPause } = comfort;
  // Keep the vital signs and both objective labels over shade in snow and in tactical view.
  const scrim = c.createLinearGradient(0, 0, 0, HUD_SCRIM_HEIGHT);
  for (const { at, colour } of HUD_SCRIM_STOPS) scrim.addColorStop(at, colour);
  c.fillStyle = scrim;
  c.fillRect(0, 0, 720, HUD_SCRIM_HEIGHT);
  line(c, 20, 106, 699, 106, '#c3d0bc42', 1.5);
  c.save();
  if (leftPause) c.translate(mirrorX(20, 253, true) - 20, 0);
  drawVitals(c, w, lang, bigText, comfort.numbers);
  c.restore();
  const vitalsDivider = mirrorX(294, 0, leftPause);
  line(c, vitalsDivider, 17, vitalsDivider, 89, EDGE, 1.5);
  const time = missionClock(w);
  const digits = formatNumber(clock(time.seconds), comfort.numbers);
  const clockX = mirrorX(385, 0, leftPause);
  text(c, lang(time.kind === 'remaining' ? 'pause.remaining' : 'brief.time'), clockX, 28, hudSize(22, bigText), MUTED, 'center', true);
  text(c, digits, clockX, 70, hudSize(digits.length <= 5 ? 42 : 30, bigText), PAPER, 'center', true);
  const killsDivider = mirrorX(475, 0, leftPause);
  line(c, killsDivider, 17, killsDivider, 89, EDGE, 1.5);
  const kills = formatNumber(w.stats.kills, comfort.numbers);
  const killsX = mirrorX(578, 0, leftPause);
  const align = leftPause ? 'left' : 'right';
  text(c, lang('hud.kills'), killsX, 28, hudSize(22, bigText), MUTED, align, true);
  text(c, kills, killsX, 70, hudSize(kills.length < 5 ? 36 : 26, bigText), PAPER, align, true);

  if (w.status === 'playing') drawPauseButton(c, leftPause);
}

export function drawPauseButton(c: Ctx, left = false): void {
  const { x, y, w: width, h } = pauseBoxes(left).pause;
  box(c, x, y, width, h, '#25352cbd', EDGE, 10);
  for (const offset of [-14, 5]) box(c, x + width / 2 + offset, y + h / 2 - 17, 9, 34, PAPER, undefined, 2);
}
