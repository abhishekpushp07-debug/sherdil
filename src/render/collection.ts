import { STAR_UNLOCKS } from '../core/data/missions.ts';
import type { Loadout, Reward } from '../core/types.ts';
import { GOLD, NIGHT, PAPER } from './cover.ts';
import { box, disc, drawSoldier, line, text, type Ctx } from './draw.ts';

export type CollectionGroup = 'weapons' | 'support' | 'milestones';
export type CollectionMilestone = { stars: number; remaining: number; reward: Reward };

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

export function cardName(label: string): string {
  const separator = label.indexOf(':');
  return separator < 0 ? label : label.slice(0, separator);
}

function card(c: Ctx, label: string, y: number, h: number, kind: EquipmentKind): void {
  box(c, LEFT + 1, y + 1, WIDTH - 2, h - 2, PANEL, EDGE, 16);
  const cy = y + h / 2;
  equipmentIcon(c, LEFT + 47, cy, kind);

  const name = cardName(label);
  const description = label.slice(name.length + 1).trim();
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

function rewardName(reward: Reward, L: Localize): string {
  switch (reward.kind) {
    case 'weapon':
    case 'passive': return cardName(L(`card.${reward.id}`));
    case 'saathi': return reward.kinds.map((kind) => cardName(L(`card.saathi.${kind}`))).join(' · ');
    case 'mode': return L('menu.endless');
    case 'coins': return `${reward.amount} ${L('reward.coins')}`;
  }
}

function drawMilestone(c: Ctx, milestone: CollectionMilestone | null, L: Localize): void {
  box(c, LEFT + 1, TOP + 1, WIDTH - 2, milestone ? 218 : 114, PANEL, EDGE, 16);
  disc(c, LEFT + 57, TOP + 58, 32, NIGHT, GOLD, 2);
  text(c, '★', LEFT + 57, TOP + 57, 34, GOLD, 'center');
  const headerY = TOP + (milestone ? 285 : 185);
  text(c, L('collection.rewards'), LEFT + 6, headerY, 28, GOLD, 'left', true);
  STAR_UNLOCKS.forEach(({ stars, reward }, i) => {
    const y = headerY + 40 + i * 116;
    const earned = !milestone || stars < milestone.stars;
    box(c, LEFT, y, WIDTH, 100, PANEL, EDGE, 14);
    text(c, (earned ? '★ ' : '☆ ') + stars, LEFT + 26, y + 50, 32, earned ? GOLD : MUTED, 'left', true);
    text(c, rewardName(reward, L), LEFT + 155, y + 50, 28, earned ? PAPER : MUTED, 'left', true);
    if (earned) text(c, '✓', LEFT + WIDTH - 38, y + 50, 32, GOLD, 'center');
  });
  if (!milestone) {
    text(c, L('collection.complete'), LEFT + 109, TOP + 58, 30, PAPER, 'left', true);
    return;
  }

  const { stars, remaining, reward } = milestone;
  const earned = stars - remaining;
  const progressWidth = WIDTH - 52;
  text(c, L('collection.next'), LEFT + 109, TOP + 38, 23, GOLD, 'left', true);
  text(c, rewardName(reward, L), LEFT + 109, TOP + 75, 34, PAPER, 'left', true);
  box(c, LEFT + 26, TOP + 118, progressWidth, 18, NIGHT, EDGE, 9);
  if (earned > 0) box(c, LEFT + 26, TOP + 118, progressWidth * (earned / stars), 18, GOLD, undefined, 9);

  const footerY = TOP + 174;
  text(c, `${earned} / ${stars}`, LEFT + 26, footerY, 30, PAPER, 'left', true);
  const right = LEFT + WIDTH - 26;
  text(c, `${remaining}`, right, footerY, 30, GOLD, 'right', true);
  text(c, L('collection.remaining'), right - c.measureText(`${remaining}`).width - 12, footerY, 26, MUTED, 'right');
}

export function drawCollection(c: Ctx, group: CollectionGroup, loadout: Loadout, milestone: CollectionMilestone | null, L: Localize): void {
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
    case 'milestones': drawMilestone(c, milestone, L); break;
  }
  c.restore();
}
