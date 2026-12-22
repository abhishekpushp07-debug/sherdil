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
