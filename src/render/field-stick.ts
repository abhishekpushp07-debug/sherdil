import { VIEW } from '../core/data/arsenal.ts';
import { clamp } from '../core/geom.ts';
import type { Vec } from '../core/types.ts';
import { disc, type Ctx } from './primitives.ts';

export type Stick = Readonly<{ origin: Readonly<Vec>; handle: Readonly<Vec> }>;

const TOP = 164;
const BOTTOM = 1172;
const BASE_RADIUS = 44;
const HANDLE_RADIUS = 18;
const OUTLINE_WIDTH = 5;
const INSET = OUTLINE_WIDTH / 2 + 4;

export function stickDisplay({ origin, handle }: Stick, radioTop: number | null): Stick {
  const dx = handle.x - origin.x;
  const dy = handle.y - origin.y;
  const baseExtent = BASE_RADIUS + INSET;
  const handleExtent = HANDLE_RADIUS + INSET;
  const x = clamp(origin.x, Math.max(baseExtent, handleExtent - dx),
    VIEW.w - Math.max(baseExtent, handleExtent + dx));
  const y = clamp(origin.y, TOP + Math.max(baseExtent, handleExtent - dy),
    (radioTop ?? BOTTOM) - Math.max(baseExtent, handleExtent + dy));
  return { origin: { x, y }, handle: { x: x + dx, y: y + dy } };
}

function outlinedDisc(c: Ctx, { x, y }: Readonly<Vec>, radius: number, fill: string): void {
  disc(c, x, y, radius, fill, 'rgba(11,29,41,0.84)', OUTLINE_WIDTH);
  c.lineWidth = 2;
  c.strokeStyle = 'rgba(255,245,223,0.88)';
  c.stroke();
}

export function drawStick(c: Ctx, stick: Stick, radioTop: number | null): void {
  const { origin, handle } = stickDisplay(stick, radioTop);
  c.save();
  outlinedDisc(c, origin, BASE_RADIUS, 'rgba(11,29,41,0.18)');
  outlinedDisc(c, handle, HANDLE_RADIUS, 'rgba(255,245,223,0.66)');
  c.restore();
}
