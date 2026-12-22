import { VIEW } from '../core/data/arsenal.ts';
import { box, PAL, text, type Ctx } from '../render/primitives.ts';

/** Paints the orientation prompt in the fitted game's logical coordinates. */
export function drawTurnCard(ctx: Ctx, label: string): void {
  const x = VIEW.w / 2, y = VIEW.h / 2;
  ctx.save();
  box(ctx, 0, 0, VIEW.w, VIEW.h, PAL.voidBlue);
  box(ctx, x - 82, y - 200, 164, 250, PAL.snow, undefined, 22);
  box(ctx, x - 70, y - 183, 140, 196, PAL.ink, undefined, 12);
  box(ctx, x - 21, y + 31, 42, 6, PAL.rockDark, undefined, 3);
  text(ctx, label, x, y + 125, 52, PAL.white, 'center', true);
  ctx.restore();
}
