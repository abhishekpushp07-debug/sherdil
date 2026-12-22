import { DT2, PLAYER2 } from './data/index.ts';
import type { World2 } from './types.ts';

export function stamina({ soldier }: World2): void {
  const value = soldier.stamina ?? PLAYER2.stamina;
  const { gait } = soldier;
  if (gait === 'sprint') {
    soldier.stamina = Math.max(0, value - PLAYER2.sprint_cost * DT2);
  } else if (gait === 'still' || gait === 'walk' || gait === 'run') {
    soldier.stamina = Math.min(PLAYER2.stamina, value + PLAYER2.refill * DT2);
  }
}
