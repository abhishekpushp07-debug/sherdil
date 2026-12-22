import { CLIMB_COST2, DT2, PLAYER2 } from './data/index.ts';
import type { Soldier, World2 } from './types.ts';

export function canRoll(soldier: Soldier): boolean {
  return (soldier.stamina ?? PLAYER2.stamina) >= PLAYER2.roll_cost && (soldier.lockTicks ?? 0) <= 0;
}

export function spendRoll(soldier: Soldier): boolean {
  if (!canRoll(soldier)) return false;
  soldier.stamina = (soldier.stamina ?? PLAYER2.stamina) - PLAYER2.roll_cost;
  return true;
}

export function stamina({ soldier }: World2): void {
  const { gait, action = 'none' } = soldier;
  if (action === 'roll') return;
  const value = soldier.stamina ?? PLAYER2.stamina;
  if (action === 'climb' || gait === 'sprint') {
    const cost = action === 'climb' ? CLIMB_COST2 : PLAYER2.sprint_cost;
    soldier.stamina = Math.max(0, value - cost * DT2);
  } else if (gait === 'still' || gait === 'walk' || gait === 'run') {
    soldier.stamina = Math.min(PLAYER2.stamina, value + PLAYER2.refill * DT2);
  }
}
