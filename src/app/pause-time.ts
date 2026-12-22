import { worldRuns, type PauseState } from './pause.ts';

/** Consume each loop frame even while stopped, discarding ticks before they reach the world. */
export function gateTicks(ticks: number, state: PauseState): number {
  return worldRuns(state) ? ticks : 0;
}
