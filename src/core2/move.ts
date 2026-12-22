import { DT2, PLAYER2, SOLDIER_RADIUS, STANCE2, STICK2 } from './data/index.ts';
import type { Input2, World2 } from './types.ts';

function clampSoldierAxis(position: number, size: number): number {
  if (size < 2 * SOLDIER_RADIUS) return size / 2;
  return Math.max(SOLDIER_RADIUS, Math.min(position, size - SOLDIER_RADIUS));
}

export function move({ soldier, size }: World2, { mx, my, sprint, stance: requestedStance }: Input2): void {
  const push = Math.sqrt(mx * mx + my * my);
  const { stance } = soldier;
  const runOrSprint = sprint && requestedStance === null ? 'sprint' : 'run';
  soldier.gait = push < STICK2.walk ? 'still' : stance === 'stand' && push >= STICK2.run ? runOrSprint : 'walk';
  let scale = 0;
  if (soldier.gait !== 'still') {
    const speed = stance === 'stand' ? PLAYER2[soldier.gait] : STANCE2[stance].speed;
    scale = speed * DT2 / push;
    soldier.facing = Math.atan2(my, mx);
  }
  soldier.pos.x = clampSoldierAxis(soldier.pos.x + mx * scale, size.w);
  soldier.pos.y = clampSoldierAxis(soldier.pos.y + my * scale, size.h);
}
