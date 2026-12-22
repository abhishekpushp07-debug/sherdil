import { clockText } from '../app/format.ts';
import { campaignRecords, endlessRecords, killBreakdown, lifetimeRecords } from '../app/records.ts';
import { equipmentFor, nextMilestone } from '../app/unlocks.ts';
import { drawCollection, type CollectionGroup } from '../render/collection.ts';
import type { Save } from '../app/save.ts';
import { drawChapterRecords, drawEnemyRecords, drawLifetimeRecords, drawMissionRecords } from '../render/records.ts';
import { NIGHT, PAPER } from '../render/cover.ts';
import { box, text, type Ctx } from '../render/draw.ts';

type Button = (label: string, x: number, y: number, width: number, height: number, go: () => void, color?: string) => void;
export type Page = 'overview' | 'enemies' | 'chapters' | 'part1' | 'part2' | CollectionGroup;

function recordTime(seconds: number | null): string | null {
  return seconds === null ? null : clockText(seconds);
}

export function backPage(page: Page): Page | null {
  if (page === 'part1' || page === 'part2') return 'chapters';
  if (page === 'weapons' || page === 'support' || page === 'milestones') return 'overview';
  return null;
}

export function drawJournal(
  c: Ctx, save: Save, page: Page, L: (key: string) => string, button: Button,
  select: (page: Page) => void, back: () => void,
  onRow: Parameters<typeof drawMissionRecords>[4],
): void {
  box(c, 0, 0, 720, 1280, NIGHT);
  const gear = page === 'weapons' || page === 'support' || page === 'milestones';
  const tabs = (choices: readonly Page[]): void => {
    const step = 660 / choices.length;
    choices.forEach((choice, i) => {
      button(L((gear ? 'collection.' : 'records.') + choice), 36 + i * step, 117, step - 12, 76,
        () => select(choice), choice === page ? '#905125' : '#183543');
    });
  };
  text(c, L(gear ? 'collection.title' : 'records.title'), 36, 62, 44, PAPER, 'left', true);
  button(L(gear ? 'records.title' : 'collection.title'), 460, 20, 224, 86,
    () => select(gear ? 'overview' : 'weapons'), '#294558');
  if (gear) {
    tabs(['weapons', 'support', 'milestones']);
    drawCollection(c, page, equipmentFor(save), nextMilestone(save), L);
  } else if (page === 'part1' || page === 'part2') {
    tabs(['part1', 'part2']);
    const chapter = campaignRecords(save).chapters[page === 'part1' ? 0 : 1]!;
    drawMissionRecords(c, chapter.missions, L, recordTime, onRow);
  } else {
    tabs(['overview', 'enemies', 'chapters']);
    if (page === 'enemies') drawEnemyRecords(c, killBreakdown(save), L);
    else if (page === 'chapters') {
      drawChapterRecords(c, campaignRecords(save).chapters, endlessRecords(save), L, recordTime);
      button(L('records.details'), 36, 1010, 648, 92, () => select('part1'), '#236073');
    } else drawLifetimeRecords(c, lifetimeRecords(save), campaignRecords(save), L, recordTime);
  }
  button(L('menu.back'), 36, 1130, 648, 100, back, '#294558');
}
