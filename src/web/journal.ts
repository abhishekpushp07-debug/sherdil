import { campaignRecords, formatPlayTime, lifetimeRecords } from '../app/records.ts';
import type { Save } from '../app/save.ts';
import { drawLifetimeRecords } from '../render/records.ts';
import { NIGHT, PAPER } from '../render/cover.ts';
import { box, text, type Ctx } from '../render/draw.ts';

type Button = (label: string, x: number, y: number, width: number, height: number, go: () => void, color?: string) => void;
export type Journal = { at: 'records' };

export function drawJournal(c: Ctx, save: Save, L: (key: string) => string, button: Button, back: () => void): void {
  box(c, 0, 0, 720, 1280, NIGHT);
  text(c, L('records.title'), 36, 64, 44, PAPER, 'left', true);
  drawLifetimeRecords(c, lifetimeRecords(save), campaignRecords(save), L, formatPlayTime);
  button(L('menu.back'), 36, 1130, 648, 100, back, '#294558');
}
