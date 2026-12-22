import { CROUCH_TICKS2, DT2, PLAYER2, SOLDIER_RADIUS, STANCE2, STICK2 } from './data/index.ts';
import type { Input2, World2 } from './types.ts';

function clampSoldierAxis(position: number, size: number): number {
  if (size < 2 * SOLDIER_RADIUS) return size / 2;
  return Math.max(SOLDIER_RADIUS, Math.min(position, size - SOLDIER_RADIUS));
}

export function changeStance({ soldier }: World2, { stance }: Input2): void {
  if (!soldier.change && stance !== null && stance !== soldier.stance
      && stance !== 'prone' && soldier.stance !== 'prone') {
    soldier.change = { to: stance, ticksLeft: CROUCH_TICKS2 };
  }
  const change = soldier.change;
  if (!change) return;
  change.ticksLeft -= 1;
  if (change.ticksLeft === 0) {
    soldier.stance = change.to;
    soldier.change = null;
  }
}

export function move({ soldier, size, tick }: World2, { mx, my, sprint, stance: requestedStance }: Input2): void {
  const push = Math.sqrt(mx * mx + my * my);
  const { stance } = soldier;
  const canSprint = stance === 'stand' && !soldier.change
    && (requestedStance === null || requestedStance === stance);
  const full = canSprint && push >= STICK2.full;
  // Count centered ticks only. The second full push keeps the gesture armed while held.
  if (full) {
    soldier.lastFullTick = tick;
  } else {
    soldier.tapArmed = canSprint && push < STICK2.walk && soldier.lastFullTick != null
      && tick - soldier.lastFullTick <= STICK2.doublePushTicks;
    if (!soldier.tapArmed) soldier.lastFullTick = null;
  }
  const runOrSprint = (canSprint && sprint) || (full && soldier.tapArmed) ? 'sprint' : 'run';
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
