import type { Vec } from '../core/types.ts';

const GROUND_CELL = 256;

export function groundKey(camX: number, camY: number, scale: number, missionId: number): string {
  return `${missionId}:${scale}:${Math.floor(camX / GROUND_CELL)}:${Math.floor(camY / GROUND_CELL)}`;
}

/** Conservative bounds in logical pixels. Keep the stroke and shadow fringe at the edges. */
export function visible(pos: Readonly<Vec>, radius: number, cam: Readonly<Vec>,
  view: Readonly<{ w: number; h: number }>): boolean {
  const reach = radius + 40;
  const x = pos.x - cam.x, y = pos.y - cam.y;
  return x >= -reach && y >= -reach && x <= view.w + reach && y <= view.h + reach;
}
