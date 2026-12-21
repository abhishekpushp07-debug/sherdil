// Icons for cards and the HUD, drawn by code. Each weapon, passive and saathi gets its own case in later phases;
// until then every id shows the same plain badge with its first two letters.
import { PAL, box, disc, text, type Ctx } from './draw.ts';

export const ICON_IDS = ['insas', 'lmg', 'sniper', 'grenade', 'mortar', 'bofors', 'bayonet', 'jacket', 'helmet', 'dawai', 'rifle', 'marksman', 'gunner', 'medic'] as const;
export type IconId = (typeof ICON_IDS)[number];

/** Draw one icon with its top-left corner at (x, y). All measurements are relative to `size`. */
export function drawIcon(c: Ctx, id: IconId, x: number, y: number, size: number): void {
  box(c, x, y, size, size, '#f4f1e8', PAL.ink, size * 0.16);
  switch (id) {
    default:
      disc(c, x + size / 2, y + size / 2, size * 0.32, PAL.olive, PAL.oliveDark, Math.max(2, size * 0.04));
      text(c, id.slice(0, 2).toUpperCase(), x + size / 2, y + size / 2, size * 0.3, PAL.white, 'center', true);
  }
}
