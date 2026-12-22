import type { Fx } from './draw.ts';
import { MAX_WEAPON_SLOTS, POWERS, WEAPON_IDS } from '../core/data/arsenal.ts';
import type { Player, World } from '../core/types.ts';
import { PAPER } from './cover.ts';
import { DEFAULT_COMFORT, formatNumber, hudSize, pauseBoxes, type Comfort } from './comfort.ts';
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

export function powerRows(player: PowerTimers): { key: TimedPower; seconds: number; colour: string; share: number }[] {
  const rows = [];
  for (const [key, colour] of TIMED_POWERS) {
    const seconds = remainingPower(player, key);
    if (seconds > 0) rows.push({ key, seconds: Math.ceil(seconds), colour, share: Math.min(1, seconds / POWERS[key].seconds) });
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

export function drawPowers(c: Ctx, w: World, lang: Localize, comfort: Readonly<Comfort> = DEFAULT_COMFORT): void {
  const { bigText } = comfort;
  const { x, y: top, w: width, h: height } = pauseBoxes(comfort.leftPause).timers;
  c.save();
  let y: number = top;
  for (const { key, seconds, colour, share } of powerRows(w.p)) {
    const mid = y + height / 2;
    const blink = seconds <= 2 && Math.floor(w.tick / 8) % 2 === 1;
    box(c, x, y, width, height, PANEL, blink ? colour : EDGE, 8);
    disc(c, x + 26, mid, 17, SHADE);
    powerIcon(c, key, x + 26, mid);
    const labelX = x + 51;
    text(c, lang(`hud.power.${key}`), labelX, mid - 3, hudSize(26, bigText), PAPER, 'left', true);
    box(c, labelX, y + 39, 109, 4, SHADE, undefined, 2);
    box(c, labelX, y + 39, 109 * share, 4, '#fff', undefined, 2);

    const timerX = x + 190;
    disc(c, timerX, mid, 18, SHADE, EDGE, 2);
    text(c, formatNumber(`${seconds}`, comfort.numbers), timerX, mid, hudSize(23, bigText), colour, 'center', true);
    y += height + 6;
  }
  c.restore();
}

function wrap(c: Ctx, label: string, width: number, size: number): string[] {
  if (!label.includes(' ')) return [label];
  c.font = `500 ${size}px system-ui, "Noto Sans Devanagari", "Noto Sans", "Inter", sans-serif`;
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

export function weaponSlots(player: Pick<Player, 'weapons'>, lang: Localize): { name: string; level: number }[] {
  const slots = [];
  for (const id of WEAPON_IDS) {
    const level = player.weapons[id];
    if (level <= 0) continue;
    slots.push({ name: lang(`hud.weapon.${id}`), level });
    if (slots.length === MAX_WEAPON_SLOTS) break;
  }
  return slots;
}

export function drawWeapons(c: Ctx, w: World, lang: Localize, comfort: Readonly<Comfort> = DEFAULT_COMFORT): void {
  c.save();
  const label = lang('hud.level');
  const size = hudSize(18, comfort.bigText);
  const width = comfort.bigText ? 110 : 92;
  weaponSlots(w.p, lang).forEach(({ name, level }, i) => {
    const x = 20 + (width + 8) * i;
    const mid = x + width / 2;
    box(c, x, 1196, width, 64, PANEL, EDGE, 8);
    text(c, formatNumber(name, comfort.numbers), mid, 1215, size, PAPER, 'center', true);
    box(c, x + 8, 1230, width - 16, 22, INSET, undefined, 5);
    text(c, formatNumber(`${label} ${level}`, comfort.numbers), mid, 1241, size, AMBER, 'center', true);
  });
  c.restore();
}

export function drawRadio(c: Ctx, fx: Fx, lang: Localize, radioTop: number | null,
  comfort: Readonly<Comfort> = DEFAULT_COMFORT): void {
  if (!fx.radio || radioTop === null) return;
  c.save();
  const { bigText } = comfort;
  const message = formatNumber(lang(fx.radio.key), comfort.numbers);
  let size = hudSize(22, bigText);
  let rows = wrap(c, message, 518, size);
  while (bigText && rows.length > 2 && size > 16) rows = wrap(c, message, 518, --size);
  const top = radioTop + 66;
  box(c, 60, top, 600, bigText ? 86 : 76, PANEL, EDGE, 8);

  const signalY = top + 44;
  disc(c, 84, signalY, 3, AMBER);
  c.strokeStyle = AMBER;
  c.lineWidth = 2.5;
  c.lineCap = 'round';
  for (const r of [8, 15]) {
    c.beginPath();
    c.arc(84, signalY, r, -Math.PI * 0.8, -Math.PI * 0.2);
    c.stroke();
  }
  line(c, 108, top + 12, 108, top + (bigText ? 74 : 64), EDGE, 2);
  text(c, lang('radio.tag'), 124, top + 15, hudSize(18, bigText), AMBER, 'left', true);
  const firstLine = rows.length === 1 ? 47 : 38;
  rows.slice(0, 2).forEach((row, i) =>
    text(c, row, 124, top + firstLine + (bigText ? 28 : 24) * i, size, PAPER));
  c.restore();
}
