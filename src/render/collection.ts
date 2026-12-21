import type { Loadout } from '../core/types.ts';
import { GOLD, NIGHT, PAPER } from './cover.ts';
import { box, disc, line, text, type Ctx } from './draw.ts';

export type CollectionGroup = 'weapons';

type Localize = (key: string) => string;

const LEFT = 36;
const TOP = 210;
const WIDTH = 648;
const PANEL = '#142b38';
const EDGE = '#355365';
const MUTED = '#c2d3d9';

function descriptionLines(c: Ctx, description: string, width: number): string[] {
  c.font = '500 26px system-ui, "Noto Sans", "Inter", sans-serif';
  const lines: string[] = [];
  let row = '';
  for (const word of description.split(/\s+/)) {
    const next = row ? `${row} ${word}` : word;
    if (row && c.measureText(next).width > width) {
      lines.push(row);
      row = word;
    } else {
      row = next;
    }
  }
  if (row) lines.push(row);
  return lines;
}

function card(c: Ctx, label: string, y: number, h: number): void {
  box(c, LEFT + 1, y + 1, WIDTH - 2, h - 2, PANEL, EDGE, 16);

  const cx = LEFT + 47;
  const cy = y + h / 2;
  disc(c, cx, cy, 28, NIGHT, EDGE);
  disc(c, cx, cy, 12, NIGHT, GOLD, 2);
  line(c, cx - 16, cy, cx - 9, cy, GOLD, 2);
  line(c, cx + 9, cy, cx + 16, cy, GOLD, 2);
  line(c, cx, cy - 16, cx, cy - 9, GOLD, 2);
  line(c, cx, cy + 9, cx, cy + 16, GOLD, 2);
  disc(c, cx, cy, 2.5, GOLD);

  const separator = label.indexOf(':');
  const name = separator < 0 ? label : label.slice(0, separator);
  const description = separator < 0 ? '' : label.slice(separator + 1).trim();
  const rows = descriptionLines(c, description, WIDTH - 120);
  const titleY = cy - rows.length * 13;
  text(c, name, LEFT + 97, titleY, 30, PAPER, 'left', true);
  rows.forEach((row, i) => text(c, row, LEFT + 97, titleY + 29 + i * 26, 26, MUTED));
}

function empty(c: Ctx, label: string, y: number): void {
  box(c, LEFT + 1, y + 1, WIDTH - 2, 80, PANEL, EDGE, 16);
  text(c, label, LEFT + 24, y + 41, 26, MUTED);
}

export function drawCollection(c: Ctx, group: CollectionGroup, loadout: Loadout, L: Localize): void {
  c.save();
  switch (group) {
    case 'weapons':
      if (!loadout.weapons.length) empty(c, L('collection.empty.weapons'), TOP);
      loadout.weapons.forEach((id, i) => card(c, L(`card.${id}`), TOP + i * 112, 102));
      break;
  }
  c.restore();
}
