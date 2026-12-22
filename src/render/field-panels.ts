import type { Fx } from './draw.ts';
import { MAX_WEAPON_SLOTS, POWERS, WEAPON_IDS } from '../core/data/arsenal.ts';
import type { Player, World } from '../core/types.ts';
import { PAPER } from './cover.ts';
import { AMBER, EDGE, PANEL } from './field-ink.ts';
import { box, disc, line, text, type Ctx } from './primitives.ts';

type Localize = (key: string) => string;

const INSET = '#27372c';
const SHADE = '#101a17';
const TIMED_POWERS = [
  ['gussa', '#ffab75'], ['goli', AMBER], ['roshni', PAPER], ['tiranga', '#54bc74'],
] as const;
type TimedPower = (typeof TIMED_POWERS)[number][0];
type PowerTimers = Pick<Player, 'gussa' | 'goli' | 'reveal' | 'tiranga'>;

function remainingPower(player: PowerTimers, key: TimedPower): number {
  return player[key === 'roshni' ? 'reveal' : key];
}

export function powerRows(player: PowerTimers): { key: TimedPower; seconds: number; colour: string }[] {
  const rows = [];
  for (const [key, colour] of TIMED_POWERS) {
    const seconds = remainingPower(player, key);
    if (seconds > 0) rows.push({ key, seconds: Math.ceil(seconds), colour });
  }
  return rows;
}

function powerIcon(c: Ctx, key: TimedPower, x: number, y: number): void {
  c.save();
  c.translate(x, y);
  switch (key) {
    case 'gussa':
      c.beginPath();
      c.moveTo(0, -13);
      c.quadraticCurveTo(1, -5, 8, -6);
      c.quadraticCurveTo(16, 10, 1, 12);
      c.quadraticCurveTo(-17, 10, -8, -3);
      c.quadraticCurveTo(-8, 2, -4, 1);
      c.quadraticCurveTo(-5, -7, 0, -13);
      c.fillStyle = '#ffab75';
      c.fill();
      break;
    case 'goli':
      for (const dx of [-8, 0, 8]) {
        box(c, dx - 2.5, -10, 5, 17, AMBER, undefined, 2.5);
        line(c, dx - 2, 10, dx + 2, 10, AMBER, 3);
      }
      break;
    case 'roshni':
      disc(c, 0, 0, 5, PAPER);
      for (let i = 0; i < 8; i++) {
        const a = i * Math.PI / 4;
        const dx = Math.cos(a), dy = Math.sin(a);
        line(c, 9 * dx, 9 * dy, 13 * dx, 13 * dy, AMBER, 2.5);
      }
      break;
    case 'tiranga':
      line(c, -10, -11, -10, 12, PAPER, 2.5);
      box(c, -8, -10, 20, 5, '#ffa452');
      box(c, -8, -5, 20, 5, PAPER);
      box(c, -8, 0, 20, 5, '#54bc74');
      disc(c, 2, -2.5, 1.5, SHADE);
      break;
  }
  c.restore();
}

export function drawPowers(c: Ctx, w: World, lang: Localize): void {
  c.save();
  let y = 179;
  for (const { key, seconds, colour } of powerRows(w.p)) {
    const mid = y + 25;
    box(c, 491, y, 218, 50, PANEL, EDGE, 8);
    disc(c, 517, mid, 17, SHADE);
    powerIcon(c, key, 517, mid);
    text(c, lang(`hud.power.${key}`), 542, mid, 26, PAPER, 'left', true);

    const timerX = 681;
    disc(c, timerX, mid, 18, SHADE, EDGE, 2);
    const start = -Math.PI / 2;
    const progress = Math.min(1, remainingPower(w.p, key) / POWERS[key].seconds);
    c.beginPath();
    c.arc(timerX, mid, 18, start, start + Math.PI * 2 * progress);
    c.strokeStyle = colour;
    c.lineWidth = 2.5;
    c.lineCap = 'round';
    c.stroke();
    text(c, `${seconds}`, timerX, mid, 23, colour, 'center', true);
    y += 56;
  }
  c.restore();
}

function wrap(c: Ctx, label: string, width: number, size: number, bold = false): string[] {
  if (!label.includes(' ')) return [label];
  c.font = `${bold ? 700 : 500} ${size}px system-ui, "Noto Sans", "Inter", sans-serif`;
  const rows: string[] = [];
  let row = '';
  for (const word of label.split(/\s+/)) {
    const next = row ? `${row} ${word}` : word;
    if (row && c.measureText(next).width > width) {
      rows.push(row);
      row = word;
    } else {
      row = next;
    }
  }
  if (row) rows.push(row);
  return rows;
}

export function drawWeapons(c: Ctx, w: World, lang: Localize): void {
  c.save();
  let slot = 0;
  for (const id of WEAPON_IDS) {
    const level = w.p.weapons[id];
    if (level <= 0) continue;
    if (slot === MAX_WEAPON_SLOTS) break;

    const x = 15 + slot * 174;
    const mid = x + 83;
    box(c, x, 1173, 166, 95, PANEL, EDGE, 8);
    const label = lang(`card.${id}`);
    const colon = label.indexOf(':');
    const name = colon < 0 ? label : label.slice(0, colon);
    const rows = wrap(c, name, 146, 25, true);
    const top = 1205 - (rows.length - 1) * 13;
    rows.forEach((row, i) => text(c, row, mid, top + 26 * i, 25, PAPER, 'center', true));

    box(c, x + 15, 1234, 136, 26, INSET, undefined, 5);
    text(c, `${lang('hud.level')} ${level}`, mid, 1247, 21, AMBER, 'center', true);
    slot++;
  }
  c.restore();
}

export function drawRadio(c: Ctx, fx: Fx, lang: Localize, radioTop: number | null): void {
  if (!fx.radio || radioTop === null) return;
  c.save();
  const rows = wrap(c, lang(fx.radio.key), 562, 28);
  const step = Math.min(29, 88 / Math.max(1, rows.length));
  const height = 45 + step * rows.length;
  const bottom = radioTop + 135;
  const top = bottom - height;
  box(c, 29, top, 662, height, PANEL, EDGE, 8);

  const signalY = top + 37;
  disc(c, 58, signalY, 3, AMBER);
  c.strokeStyle = AMBER;
  c.lineWidth = 2.5;
  c.lineCap = 'round';
  for (const r of [8, 15]) {
    c.beginPath();
    c.arc(58, signalY, r, -Math.PI * 0.8, -Math.PI * 0.2);
    c.stroke();
  }
  line(c, 85, top + 15, 85, bottom - 15, EDGE, 2);
  text(c, lang('radio.tag'), 106, top + 22, 21, AMBER, 'left', true);
  rows.forEach((row, i) => text(c, row, 106, top + 45 + step * (i + 0.25), step - 1, PAPER));
  c.restore();
}
