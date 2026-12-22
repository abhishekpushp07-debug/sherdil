import { DT2, PLAYER2, SOLDIER_RADIUS, STICK2 } from './data/index.ts';
import type { Input2, World2 } from './types.ts';

function clampSoldierAxis(position: number, size: number): number {
  if (size < 2 * SOLDIER_RADIUS) return size / 2;
  return Math.max(SOLDIER_RADIUS, Math.min(position, size - SOLDIER_RADIUS));
}

export function move({ soldier, size }: World2, { mx, my }: Input2): void {
  const push = Math.sqrt(mx * mx + my * my);
  soldier.gait = push < STICK2.walk ? 'still' : push < STICK2.run ? 'walk' : 'run';
  const scale = soldier.gait === 'still' ? 0 : PLAYER2[soldier.gait] * DT2 / push;
  soldier.pos.x = clampSoldierAxis(soldier.pos.x + mx * scale, size.w);
  soldier.pos.y = clampSoldierAxis(soldier.pos.y + my * scale, size.h);
  if (soldier.gait !== 'still') soldier.facing = Math.atan2(my, mx);
}
