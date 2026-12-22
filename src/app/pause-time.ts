import { worldRuns, type PauseState } from './pause.ts';

/** Consume each loop frame even while stopped, discarding ticks before they reach the world. */
export function gateTicks(ticks: number, state: PauseState): number {
  return worldRuns(state) ? ticks : 0;
}

/** Volume multiplier for the phase 77 music player. */
export function musicLevel(state: PauseState, musicOn: boolean): number {
  if (!musicOn) return 0;
  return worldRuns(state) ? 1 : 0.4;
}
