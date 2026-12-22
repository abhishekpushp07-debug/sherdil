import { CLIMB_COST2, DT2, EXHAUSTION_TICKS2, PLAYER2, STAMINA_WEIGHT2 } from './data/index.ts';
import type { Soldier, World2 } from './types.ts';

function costMultiplier(soldier: Soldier): number {
  const { loadThreshold, multiplier } = STAMINA_WEIGHT2;
  const load = (soldier.load ?? 0) > loadThreshold ? multiplier : 1;
  const weapon = (soldier.heavy ?? false) ? multiplier : 1;
  return load * weapon;
}

function spend(soldier: Soldier, cost: number): void {
  const value = soldier.stamina ?? PLAYER2.stamina;
  soldier.stamina = Math.max(0, value - cost * costMultiplier(soldier));
  if (value > 0 && soldier.stamina === 0) {
    soldier.tiredPending = true;
    if ((soldier.lockTicks ?? 0) <= 0) soldier.lockTicks = EXHAUSTION_TICKS2;
  }
}

export function canRoll(soldier: Soldier): boolean {
  const cost = PLAYER2.roll_cost * costMultiplier(soldier);
  return (soldier.stamina ?? PLAYER2.stamina) >= cost && (soldier.lockTicks ?? 0) <= 0;
}

export function spendRoll(soldier: Soldier): boolean {
  if (!canRoll(soldier)) return false;
  spend(soldier, PLAYER2.roll_cost);
  return true;
}

export function stamina({ soldier, events }: World2): void {
  const { gait, action = 'none', lockTicks = 0 } = soldier;
  const usesGait = action === 'none'
    || (typeof action === 'object' && (action.k === 'swap' || action.k === 'reload'));
  if (action === 'climb' || (usesGait && gait === 'sprint')) {
    const cost = action === 'climb' ? CLIMB_COST2 : PLAYER2.sprint_cost;
    spend(soldier, cost * DT2);
  } else if (usesGait && (gait === 'still' || gait === 'walk' || gait === 'run')) {
    const value = soldier.stamina ?? PLAYER2.stamina;
    soldier.stamina = Math.min(PLAYER2.stamina, value + PLAYER2.refill * DT2);
  }
  if (lockTicks > 0) soldier.lockTicks = lockTicks - 1;
  if (soldier.tiredPending) {
    delete soldier.tiredPending;
    events.push({ type: 'tired' });
  }
}
