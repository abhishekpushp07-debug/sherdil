import type { Vec } from '../core/types.ts';

export const PLANE_SECONDS = 1;
export const PLANE_OUTLINE = [
  [66, 0], [38, -9], [16, -10], [2, -55], [-13, -55], [-10, -10],
  [-38, -7], [-52, -22], [-64, -22], [-59, 0], [-64, 22], [-52, 22],
  [-38, 7], [-10, 10], [-13, 55], [2, 55], [16, 10], [38, 9],
] as const;

export function planePos(center: Readonly<Vec>, angle: number, age: number): Vec | null {
  if (!Number.isFinite(angle) || !Number.isFinite(age) || age < 0 || age > PLANE_SECONDS) return null;
  const distance = 1200 * (age / PLANE_SECONDS - 0.5);
  return { x: center.x + Math.cos(angle) * distance, y: center.y + Math.sin(angle) * distance };
}

export function tintAlpha(secondsLeft: number): number {
  return Math.max(0, Math.min(2, secondsLeft)) * 0.06;
}

export function crateBob(t: number, x: number) {
  const lift = 2 - 2 * Math.cos(t * 4 + x * 0.01);
  return { lift, radius: 15 - lift };
}
