import { applySettings, toggle, type SettingsHooks } from './settings.ts';
import type { Save } from './save.ts';
import type { Status } from '../core/types.ts';

export type PauseState =
  | { readonly kind: 'running' }
  | { readonly kind: 'paused' }
  | { readonly kind: 'confirm' }
  | { readonly kind: 'countdown'; readonly seconds: number };

export function worldRuns(state: PauseState): boolean {
  return state.kind === 'running';
}

export type PauseEvent = 'back' | 'open' | 'resume' | 'restart' | 'yes' | 'no';

export function pauseStep(state: PauseState, event: PauseEvent): PauseState {
  if (event === 'back') return state.kind === 'paused' ? { kind: 'countdown', seconds: 3 } : { kind: 'paused' };
  switch (state.kind) {
    case 'running':
    case 'countdown':
      if (event === 'open') return { kind: 'paused' };
      break;
    case 'paused':
      if (event === 'resume') return { kind: 'countdown', seconds: 3 };
      if (event === 'restart') return { kind: 'confirm' };
      break;
    case 'confirm':
      if (event === 'yes') return { kind: 'running' };
      if (event === 'no') return { kind: 'paused' };
      break;
  }
  return state;
}

// Uneven frame deltas can leave tiny residues at exact second boundaries.
const COUNTDOWN_EPSILON = 1e-9;

export function tickCountdown(state: PauseState, dtSeconds: number): PauseState {
  if (state.kind !== 'countdown' || !Number.isFinite(dtSeconds) || dtSeconds <= 0) return state;
  const seconds = state.seconds - dtSeconds;
  return seconds <= COUNTDOWN_EPSILON ? { kind: 'running' } : { kind: 'countdown', seconds };
}

export function countdownNumber(state: PauseState): 3 | 2 | 1 | null {
  if (state.kind !== 'countdown') return null;
  const number = Math.ceil(state.seconds - COUNTDOWN_EPSILON);
  return number === 3 || number === 2 || number === 1 ? number : null;
}

export function cardsShown(status: Status, state: PauseState): boolean {
  return status === 'choosing' && worldRuns(state);
}

export function leaveMission(save: Save) {
  return { screen: { at: 'missions' }, save } as const;
}

export function togglePauseSetting(save: Save, key: 'sound' | 'music' | 'blood' | 'shake', hooks: SettingsHooks, write: () => void): void {
  const next = toggle(save, key);
  applySettings(save, next, hooks);
  Object.assign(save, next);
  write();
}
