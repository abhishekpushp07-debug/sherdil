import type { Vec } from '../core/types.ts';

export const PLANE_SECONDS = 1;

export function planePos(center: Readonly<Vec>, angle: number, age: number): Vec | null {
  if (!Number.isFinite(angle) || !Number.isFinite(age) || age < 0 || age > PLANE_SECONDS) return null;
  const distance = 1200 * (age / PLANE_SECONDS - 0.5);
  return { x: center.x + Math.cos(angle) * distance, y: center.y + Math.sin(angle) * distance };
}
