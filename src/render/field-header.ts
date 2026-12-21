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

export function drawVitals(c: Ctx, { p }: World, lang: Localize): void {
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
