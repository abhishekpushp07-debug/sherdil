import { clock, missionClock } from './status.ts';
import { joshNeed } from '../core/data/arsenal.ts';
import { clamp } from '../core/geom.ts';
import type { World } from '../core/types.ts';
import { GOLD, PAPER } from './cover.ts';
import { box, disc, line, text, type Ctx } from './primitives.ts';

type Localize = (key: string) => string;

function bar(c: Ctx, y: number, ratio: number, color: string): void {
  box(c, 20, y, 253, 10, '#3d5665', undefined, 5);
  const width = 253 * clamp(ratio, 0, 1);
  if (width > 0) box(c, 20, y, width, 10, color, undefined, 5);
}

function drawVitals(c: Ctx, { p }: World, lang: Localize): void {
  const hp = clamp(Math.ceil(p.hp), 0, p.maxHp);
  const critical = p.hp < p.maxHp * 0.3;
  const color = critical ? '#ff8d79' : '#69e1b3';
  // The plus turns into an exclamation mark at critical health.
  line(c, 31, 14, 31, critical ? 25 : 32, color, 6);
  if (critical) disc(c, 31, 34, 3, color);
  else line(c, 22, 23, 40, 23, color, 6);
  text(c, `${hp} / ${p.maxHp}`, 54, 24, 26, critical ? color : PAPER, 'left', true);
  bar(c, 43, p.hp / p.maxHp, color);

  const need = joshNeed(p.level);
  text(c, `${lang('hud.level')} ${p.level}`, 20, 71, 23, GOLD, 'left', true);
  text(c, `${clamp(Math.floor(p.xp), 0, need)} / ${need}`, 273, 71, 21, PAPER, 'right', true);
  bar(c, 88, p.xp / need, GOLD);
}

export const PAUSE_BUTTON = { x: 604, y: 8, w: 102, h: 90 } as const;

export function drawHeader(c: Ctx, w: World, lang: Localize): void {
  box(c, 0, 0, 720, 106, '#0b1d29f5');
  drawVitals(c, w, lang);
  line(c, 294, 17, 294, 89, '#395465', 2);
  const time = missionClock(w);
  const digits = clock(time.seconds);
  text(c, lang(time.kind === 'remaining' ? 'pause.remaining' : 'brief.time'), 385, 28, 22, '#adcedc', 'center', true);
  text(c, digits, 385, 70, digits.length <= 5 ? 42 : 30, PAPER, 'center', true);
  line(c, 475, 17, 475, 89, '#395465', 2);
  text(c, lang('hud.kills'), 539, 28, 22, '#adcedc', 'center', true);
  const kills = String(w.stats.kills);
  text(c, kills, 539, 70, kills.length < 5 ? 36 : 26, PAPER, 'center', true);

  if (w.status === 'playing') {
    const { x, y, w: width, h } = PAUSE_BUTTON;
    box(c, x, y, width, h, '#203e50', '#466175', 16);
    for (const offset of [-18, 6]) box(c, x + width / 2 + offset, y + h / 2 - 19, 12, 38, PAPER, undefined, 3);
  }
}
