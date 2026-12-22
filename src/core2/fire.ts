import { handsBusy } from './move.ts';
import type { Soldier } from './types.ts';

export function canFire(soldier: Soldier): boolean {
  return soldier.gun != null && !handsBusy(soldier) && (soldier.action ?? 'none') === 'none';
}
