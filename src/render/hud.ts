import type { World } from '../core/types.ts';
import type { Fx } from './draw.ts';
import type { Ctx } from './primitives.ts';
import { drawPowers, drawRadio, drawWeapons } from './field-panels.ts';
import { drawObjective } from './field-objective.ts';
import { drawHeader } from './field-header.ts';
export { healthView, pulseAlpha, joshFraction, hudClock, killsText } from './field-header.ts';
export { goalText } from './field-goals.ts';
export { PAUSE_BUTTON as PAUSE_BOX } from './field-header.ts';
export { powerRows, weaponSlots } from './field-panels.ts';

export function drawHud(c: Ctx, w: World, fx: Fx, lang: (key: string) => string, radioTop: number | null): void {
  drawHeader(c, w, lang);
  drawObjective(c, w, lang);
  drawWeapons(c, w, lang);
  drawPowers(c, w, lang);
  drawRadio(c, fx, lang, radioTop);
}
