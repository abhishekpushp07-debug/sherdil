import type { Loadout } from '../core/types.ts';
import { GOLD, NIGHT, PAPER } from './cover.ts';
import { box, disc, drawSoldier, line, text, type Ctx } from './draw.ts';

export type CollectionGroup = 'weapons' | 'support';

type Localize = (key: string) => string;
type EquipmentKind = 'weapon' | 'passive' | 'saathi';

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

function equipmentIcon(c: Ctx, cx: number, cy: number, kind: EquipmentKind): void {
  disc(c, cx, cy, 28, NIGHT, EDGE);
  if (kind === 'saathi') {
    drawSoldier(c, cx - 3, cy - 1, -0.4, GOLD, false);
    return;
  }
  if (kind === 'passive') {
    c.beginPath();
    c.moveTo(cx - 12, cy - 10);
    c.lineTo(cx, cy - 16);
    c.lineTo(cx + 12, cy - 10);
    c.quadraticCurveTo(cx + 12, cy + 9, cx, cy + 15);
    c.quadraticCurveTo(cx - 12, cy + 9, cx - 12, cy - 10);
    c.closePath();
    c.lineWidth = 2.5;
    c.strokeStyle = GOLD;
    c.stroke();
    line(c, cx, cy - 7, cx, cy + 6, GOLD, 2);
    return;
  }
  disc(c, cx, cy, 12, NIGHT, GOLD, 2);
  line(c, cx - 16, cy, cx - 9, cy, GOLD, 2);
  line(c, cx + 9, cy, cx + 16, cy, GOLD, 2);
  line(c, cx, cy - 16, cx, cy - 9, GOLD, 2);
  line(c, cx, cy + 9, cx, cy + 16, GOLD, 2);
  disc(c, cx, cy, 2.5, GOLD);
}

function card(c: Ctx, label: string, y: number, h: number, kind: EquipmentKind): void {
  box(c, LEFT + 1, y + 1, WIDTH - 2, h - 2, PANEL, EDGE, 16);
  const cy = y + h / 2;
  equipmentIcon(c, LEFT + 47, cy, kind);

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
  const rows = descriptionLines(c, label, WIDTH - 48);
  const start = y + 41 - (rows.length - 1) * 13;
  rows.forEach((row, i) => text(c, row, LEFT + 24, start + i * 26, 26, MUTED));
}

function supportSection(c: Ctx, y: number, labels: readonly string[], kind: 'passive' | 'saathi', L: Localize): number {
  const section = kind === 'passive' ? 'passives' : 'saathi';
  const title = L(`collection.${section}`);
  text(c, title, LEFT + 4, y + 17, 26, GOLD, 'left', true);
  line(c, LEFT + 22 + c.measureText(title).width, y + 17, LEFT + WIDTH - 4, y + 17, EDGE, 2);
  const start = y + 40;
  if (labels.length === 0) empty(c, L(`collection.empty.${section}`), start);
  labels.forEach((label, i) => card(c, label, start + i * 100, 92, kind));
  return start + Math.max(1, labels.length) * 100 + 8;
}

export function drawCollection(c: Ctx, group: CollectionGroup, loadout: Loadout, L: Localize): void {
  c.save();
  switch (group) {
    case 'weapons':
      if (!loadout.weapons.length) empty(c, L('collection.empty.weapons'), TOP);
      loadout.weapons.forEach((id, i) => card(c, L(`card.${id}`), TOP + i * 112, 102, 'weapon'));
      break;
    case 'support': {
      const nextY = supportSection(c, TOP, loadout.passives.map((id) => L(`card.${id}`)), 'passive', L);
      supportSection(c, nextY, loadout.saathi.map((id) => L(`card.saathi.${id}`)), 'saathi', L);
      break;
    }
  }
  c.restore();
}
