import type { Box } from './screens.ts';

const boxes = [
  { x: 60, y: 400, w: 600, h: 190 },
  { x: 60, y: 620, w: 600, h: 190 },
  { x: 60, y: 840, w: 600, h: 190 },
] as const satisfies readonly Box[];

const cardIndices = [0, 1, 2] as const;
export type CardIndex = typeof cardIndices[number];

export function cardBoxes(): readonly [Box, Box, Box] {
  return boxes;
}

export function cardHit(x: number, y: number): CardIndex | null {
  for (const index of cardIndices) {
    const box = boxes[index];
    if (x >= box.x && x <= box.x + box.w && y >= box.y && y <= box.y + box.h) return index;
  }
  return null;
}

export type CardSelection =
  | { readonly kind: 'idle' }
  | { readonly kind: 'chosen'; readonly index: CardIndex; readonly elapsed: number };

const animationMs = 120;

export function chooseCard(state: CardSelection, index: CardIndex | null, openMs = 200): CardSelection {
  if (openMs < 200 || state.kind === 'chosen' || index === null) return state;
  return { kind: 'chosen', index, elapsed: 0 };
}

export function tickCards(state: CardSelection, ms: number): {
  state: CardSelection;
  scale: number;
  pick: CardIndex | null;
} {
  if (state.kind === 'idle') return { state, scale: 1, pick: null };
  const delta = Number.isFinite(ms) ? Math.max(0, ms) : 0;
  const elapsed = state.elapsed + delta;
  if (elapsed >= animationMs) return { state: { kind: 'idle' }, scale: 1, pick: state.index };

  const progress = elapsed / animationMs;
  const scale = 1 + 0.045 * progress * (2 - progress);
  return { state: { ...state, elapsed }, scale, pick: null };
}
