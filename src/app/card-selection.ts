import type { Box } from './screens.ts';

const boxes = [
  { x: 60, y: 400, w: 600, h: 190 },
  { x: 60, y: 620, w: 600, h: 190 },
  { x: 60, y: 840, w: 600, h: 190 },
] as const satisfies readonly Box[];

export function cardBoxes(): readonly [Box, Box, Box] {
  return boxes;
}
