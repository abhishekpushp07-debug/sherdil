import type { Ctx } from '../render/primitives.ts';
import { drawStick as drawFieldStick } from '../render/field-stick.ts';
import { stickVector, type Stick } from './stick.ts';

// The thumb reaches full speed at 60 units. Scale the indicator to the visible ring.
const RING_RADIUS = 44;

export function drawStick(ctx: Ctx, stick: Stick, radioTop: number | null = null): void {
  if (stick.kind === 'off') return;
  const { ox, oy } = stick;
  const { mx, my } = stickVector(stick);
  ctx.save();
  ctx.globalAlpha = 0.5;
  drawFieldStick(ctx, {
    origin: { x: ox, y: oy },
    handle: { x: ox + mx * RING_RADIUS, y: oy + my * RING_RADIUS },
  }, radioTop);
  ctx.restore();
}
