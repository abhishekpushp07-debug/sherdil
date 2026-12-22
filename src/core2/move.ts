import { CROUCH_TICKS2, DT2, PLAYER2, PRONE_TICKS2, SOLDIER_RADIUS, STANCE2, STICK2 } from './data/index.ts';
import type { Input2, Soldier, World2 } from './types.ts';

function clampSoldierAxis(position: number, size: number): number {
  if (size < 2 * SOLDIER_RADIUS) return size / 2;
  return Math.max(SOLDIER_RADIUS, Math.min(position, size - SOLDIER_RADIUS));
}

// The phase 5 fire system must check this before firing.
export function handsBusy(soldier: Soldier): boolean {
  return soldier.change != null || soldier.gait === 'sprint';
}

export function changeStance({ soldier }: World2, { stance }: Input2): void {
  if (stance === soldier.stance) {
    if (soldier.change) soldier.change = null;
    return;
  }
  if (stance !== null && stance !== soldier.change?.to) {
    const ticksLeft = stance === 'prone' || soldier.stance === 'prone' ? PRONE_TICKS2 : CROUCH_TICKS2;
    soldier.change = { to: stance, ticksLeft };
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
  const { stance, change } = soldier;
  const standing = stance === 'stand' && !change;
  const canSprint = standing && (requestedStance === null || requestedStance === stance)
    && (soldier.lockTicks ?? 0) <= 0 && (soldier.stamina ?? PLAYER2.stamina) > 0;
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
  soldier.gait = push < STICK2.walk ? 'still' : standing && push >= STICK2.run ? runOrSprint : 'walk';
  let scale = 0;
  if (soldier.gait !== 'still') {
    const speed = change
      ? Math.min(STANCE2[stance].speed, STANCE2[change.to].speed)
      : stance === 'stand' ? PLAYER2[soldier.gait] : STANCE2[stance].speed;
    scale = speed * DT2 / push;
    soldier.facing = Math.atan2(my, mx);
  }
  soldier.pos.x = clampSoldierAxis(soldier.pos.x + mx * scale, size.w);
  soldier.pos.y = clampSoldierAxis(soldier.pos.y + my * scale, size.h);
}
