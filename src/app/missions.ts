import { ENDLESS, MISSIONS } from '../core/data/missions.ts';
import { clamp } from '../core/geom.ts';
import { unlocked } from './progress.ts';
import type { Save } from './save.ts';
import type { Box } from './screens.ts';

function idsFor(part: 1 | 2): readonly number[] {
  return Object.freeze(MISSIONS.filter(m => m.part === part && m.id !== ENDLESS.id).map(m => m.id));
}

const BLOCKS = Object.freeze([idsFor(1), idsFor(2)] as const);

export function missionBlocks(): readonly [readonly number[], readonly number[]] {
  return BLOCKS;
}

export function tileBox(id: number): Box {
  if (!Number.isInteger(id) || id < 1 || id > 20) throw new RangeError(`No campaign tile for mission ${id}`);
  const index = id - 1;
  const row = Math.floor((index % 10) / 2);
  return { x: 40 + (index % 2) * 330, y: (id <= 10 ? 110 : 690) + row * 102, w: 310, h: 90 };
}

export function isOpen(stars: Readonly<Record<number, number>>, id: number): boolean {
  const part2Open = (stars[10] ?? 0) > 0;
  if (!part2Open && BLOCKS[1].includes(id)) return false;
  return id !== ENDLESS.id && unlocked({ stars }, id);
}

export function starRow(n: number): string {
  const filled = Number.isNaN(n) ? 0 : clamp(Math.floor(n), 0, 3);
  return '★'.repeat(filled) + '☆'.repeat(3 - filled);
}

type TileDetails = {
  readonly id: number;
  readonly nameKey: `m${number}.name`;
  readonly box: Box;
};

export type TileView = TileDetails & (
  | { readonly kind: 'open'; readonly stars: string }
  | { readonly kind: 'locked' }
);

export function tileView(save: Pick<Save, 'stars'>, id: number): TileView {
  const tile: TileDetails = { id, nameKey: `m${id}.name`, box: tileBox(id) };
  if (!isOpen(save.stars, id)) return { ...tile, kind: 'locked' };
  return { ...tile, kind: 'open', stars: starRow(save.stars[id] ?? 0) };
}
