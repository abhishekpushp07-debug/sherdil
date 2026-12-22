import { bossShielded } from '../core/foes.ts';
import { DEFAULT_COMFORT, hudSize, type Comfort } from './comfort.ts';
import { EDGE, PANEL } from './field-ink.ts';
import type { World } from '../core/types.ts';
import type { Fx } from './draw.ts';
import { box, text, type Ctx } from './primitives.ts';
import { drawPowers, drawRadio, drawWeapons } from './field-panels.ts';
import { drawObjective } from './field-objective.ts';
import { drawHeader, PAUSE_BUTTON as PAUSE_BOX } from './field-header.ts';
export { healthView, pulseAlpha, joshFraction, hudClock, killsText } from './field-header.ts';
export { goalText } from './field-goals.ts';
export { PAUSE_BOX };
export { powerRows, weaponSlots } from './field-panels.ts';
export { goalTargets, edgeArrow, arrowList, crateTargets } from './hud-edge.ts';
export { hudSize };

export function drawHud(c: Ctx, w: World, fx: Fx, lang: (key: string) => string, radioTop: number | null,
  comfort: Readonly<Comfort> = DEFAULT_COMFORT): void {
  drawHeader(c, w, lang, comfort);
  drawObjective(c, w, lang, comfort);
  const fraction = bossView(w);
  if (fraction !== null) {
    const { p } = w;
    const width = p.gussa || p.reveal || p.tiranga || p.goli ? 335 : 480;
    const shielded = bossShielded(w);
    const color = shielded ? '#b7d7e9' : '#ffad91';
    // Once the bunkers fall, the objective row already names the Commander
    // and shows the same percentage. Return that line of space to the field.
    box(c, 145, 166, width, shielded ? 50 : 24, PANEL, EDGE, 7);
    if (shielded) {
      const size = hudSize(21, comfort.bigText);
      text(c, lang('hud.boss'), 157, 183, size, color, 'left', true);
      text(c, Math.ceil(fraction * 100) + '%', 133 + width, 183, size, color, 'right', true);
    }
    const barY = shielded ? 200 : 174;
    box(c, 157, barY, width - 24, 8, '#bed1ba40', undefined, 3);
    box(c, 157, barY, (width - 24) * fraction, 8, color, undefined, 3);
  }
  drawWeapons(c, w, lang, comfort);
  drawPowers(c, w, lang, comfort);
  drawRadio(c, fx, lang, radioTop, comfort);
}

export function hudHit(x: number, y: number): 'pause' | null {
  const b = PAUSE_BOX;
  return x >= b.x && x <= b.x + b.w && y >= b.y && y <= b.y + b.h ? 'pause' : null;
}

export function bossView(w: World): number | null {
  if (w.m.objective.kind !== 'boss') return null;
  const boss = w.enemies.find(e => e.kind === 'boss' && e.hp > 0);
  return boss ? Math.min(1, boss.hp / boss.maxHp) : null;
}
