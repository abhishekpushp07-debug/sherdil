export type PauseState =
  | { readonly kind: 'running' }
  | { readonly kind: 'paused' }
  | { readonly kind: 'confirm' }
  | { readonly kind: 'countdown'; readonly seconds: number };

export function worldRuns(state: PauseState): boolean {
  return state.kind === 'running';
}

export type PauseEvent = 'open' | 'resume' | 'restart' | 'yes' | 'no';

export function pauseStep(state: PauseState, event: PauseEvent): PauseState {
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
