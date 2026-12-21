import { campaignRecords, formatPlayTime, lifetimeRecords } from '../app/records.ts';
import { equipmentFor } from '../app/unlocks.ts';
import { drawCollection, type CollectionGroup } from '../render/collection.ts';
import type { Save } from '../app/save.ts';
import { drawLifetimeRecords } from '../render/records.ts';
import { NIGHT, PAPER } from '../render/cover.ts';
import { box, text, type Ctx } from '../render/draw.ts';

type Button = (label: string, x: number, y: number, width: number, height: number, go: () => void, color?: string) => void;
type Page = 'overview' | CollectionGroup;
export type Journal = { at: 'records'; page: Page };

export function drawJournal(
  c: Ctx, save: Save, page: Page, L: (key: string) => string, button: Button,
  select: (page: Page) => void, back: () => void,
): void {
  box(c, 0, 0, 720, 1280, NIGHT);
  const gear = page === 'weapons';
  text(c, L(gear ? 'collection.title' : 'records.title'), 36, 62, 44, PAPER, 'left', true);
  button(L(gear ? 'records.title' : 'collection.title'), 460, 20, 224, 86,
    () => select(gear ? 'overview' : 'weapons'), '#294558');
  if (gear) {
    drawCollection(c, page, equipmentFor(save), L);
  } else {
    drawLifetimeRecords(c, lifetimeRecords(save), campaignRecords(save), L, formatPlayTime);
  }
  button(L('menu.back'), 36, 1130, 648, 100, back, '#294558');
}
