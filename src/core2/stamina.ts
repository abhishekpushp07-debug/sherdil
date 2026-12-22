import { CLIMB_COST2, DT2, EXHAUSTION_TICKS2, PLAYER2 } from './data/index.ts';
import type { Soldier, World2 } from './types.ts';

function spend(soldier: Soldier, cost: number): void {
  const value = soldier.stamina ?? PLAYER2.stamina;
  soldier.stamina = Math.max(0, value - cost);
  if (value > 0 && soldier.stamina === 0 && (soldier.lockTicks ?? 0) <= 0) {
    soldier.lockTicks = EXHAUSTION_TICKS2;
  }
}

export function canRoll(soldier: Soldier): boolean {
  return (soldier.stamina ?? PLAYER2.stamina) >= PLAYER2.roll_cost && (soldier.lockTicks ?? 0) <= 0;
}

export function spendRoll(soldier: Soldier): boolean {
  if (!canRoll(soldier)) return false;
  spend(soldier, PLAYER2.roll_cost);
  return true;
}

export function stamina({ soldier }: World2): void {
  const { gait, action = 'none', lockTicks = 0 } = soldier;
  if (action === 'climb' || (action === 'none' && gait === 'sprint')) {
    const cost = action === 'climb' ? CLIMB_COST2 : PLAYER2.sprint_cost;
    spend(soldier, cost * DT2);
  } else if (action === 'none' && (gait === 'still' || gait === 'walk' || gait === 'run')) {
    const value = soldier.stamina ?? PLAYER2.stamina;
    soldier.stamina = Math.min(PLAYER2.stamina, value + PLAYER2.refill * DT2);
  }
  if (lockTicks > 0) soldier.lockTicks = lockTicks - 1;
}
