export type PauseState =
  | { readonly kind: 'running' }
  | { readonly kind: 'paused' }
  | { readonly kind: 'confirm' }
  | { readonly kind: 'countdown'; readonly seconds: number };

export function worldRuns(state: PauseState): boolean {
  return state.kind === 'running';
}
