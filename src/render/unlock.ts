import { VIEW } from '../core/data/arsenal.ts';
import { NIGHT, PAPER } from './cover.ts';
import { drawIcon, ICON_IDS, type IconId } from './icons.ts';
import { disc, line, type Ctx } from './primitives.ts';

type Area = { x: number; y: number; w: number; h: number };
type Boxes = { panel: Area; title: Area; icon: Area; copy: Area };
type Picture = { kind: 'weapon' | 'saathi' | 'passive' | 'mode'; id: string };

const font = 'system-ui, "Noto Sans Devanagari", "Noto Sans", sans-serif';
const ids = new Set<string>(ICON_IDS);
const isIconId = (id: string): id is IconId => ids.has(id);

function tabletPath(c: Ctx, { x, y, w, h }: Area, inset: number, cut: number): void {
  const left = x + inset, right = x + w - inset, top = y + inset, bottom = y + h - inset;
  c.beginPath(); c.moveTo(left + cut, top); c.lineTo(right - cut, top);
  c.lineTo(right, top + cut); c.lineTo(right, bottom - cut);
  c.lineTo(right - cut, bottom); c.lineTo(left + cut, bottom);
  c.lineTo(left, bottom - cut); c.lineTo(left, top + cut); c.closePath();
}

function tablet(c: Ctx, area: Area): void {
  const { x, y, w, h } = area;
  const slate = c.createLinearGradient(x, y, x + w * .28, y + h);
  slate.addColorStop(0, '#263a42'); slate.addColorStop(.51, '#132a36'); slate.addColorStop(1, '#0b1b26');
  const metal = c.createLinearGradient(x, y, x + w, y + h);
  metal.addColorStop(0, '#eed4a2'); metal.addColorStop(.29, '#9b8051');
  metal.addColorStop(.56, '#cbae79'); metal.addColorStop(1, '#6c5d45');

  tabletPath(c, area, 2, 19);
  c.shadowColor = '#020b11'; c.shadowBlur = 25; c.shadowOffsetY = 10;
  c.fillStyle = slate; c.fill();
  c.shadowBlur = 0; c.shadowOffsetY = 0; c.shadowColor = '#00000000';
  c.strokeStyle = metal; c.lineWidth = 3; c.stroke();
  tabletPath(c, area, 9, 14);
  c.strokeStyle = '#af9a6c62'; c.lineWidth = 1; c.stroke();
}

function rays(c: Ctx, { x, y, w, h }: Area): void {
  const cx = x + w / 2, cy = y + h / 2, radius = Math.max(w, h) * .97;
  c.save();
  c.translate(cx, cy); c.scale(1, h * .67 / radius);
  const glow = c.createRadialGradient(0, 0, w * .18, 0, 0, radius);
  glow.addColorStop(0, '#d3ab673d'); glow.addColorStop(.69, '#bc925c26');
  glow.addColorStop(1, '#a3805200');
  c.fillStyle = glow; c.fillRect(-radius, -radius, radius * 2, radius * 2);

  const beam = c.createRadialGradient(0, 0, w * .27, 0, 0, radius);
  beam.addColorStop(0, '#e8bd7538'); beam.addColorStop(.65, '#d8b1712c');
  beam.addColorStop(1, '#bf995a00');
  c.fillStyle = beam;
  for (let i = 0; i < 12; i++) {
    const a = i * Math.PI / 6 + Math.PI / 12;
    c.beginPath(); c.moveTo(0, 0);
    c.lineTo(Math.cos(a - .084) * radius, Math.sin(a - .084) * radius);
    c.lineTo(Math.cos(a + .084) * radius, Math.sin(a + .084) * radius);
    c.closePath(); c.fill();
  }
  c.restore();
}

function modeMedallion(c: Ctx, x: number, y: number, size: number, endless: boolean): void {
  c.save(); c.translate(x + size / 2, y + size / 2); c.scale(size / 100, size / 100);
  const face = c.createLinearGradient(-34, -40, 40, 37);
  face.addColorStop(0, '#56707a'); face.addColorStop(.48, '#253f4a'); face.addColorStop(1, NIGHT);
  c.beginPath(); c.arc(0, 0, 45, 0, Math.PI * 2);
  c.fillStyle = face; c.fill(); c.strokeStyle = '#dfbf84'; c.lineWidth = 2.3; c.stroke();
  disc(c, 0, 0, 40, '#00000000', '#a48b5c', 1);
  disc(c, 0, 0, 35, '#0b1d2970', '#e7c88d45', 1);
  c.beginPath();
  if (endless) {
    c.moveTo(0, 0); c.bezierCurveTo(-37, -40, -37, 40, 0, 0);
    c.bezierCurveTo(37, -40, 37, 40, 0, 0);
  } else {
    c.moveTo(0, -19); c.lineTo(20, 0); c.lineTo(0, 19); c.lineTo(-20, 0); c.closePath();
  }
  const gold = c.createLinearGradient(0, -15, 0, 15);
  gold.addColorStop(0, '#fff1be'); gold.addColorStop(.45, '#e3bb74'); gold.addColorStop(1, '#a6793d');
  c.lineJoin = 'round'; c.lineCap = 'round';
  c.strokeStyle = '#071721'; c.lineWidth = 9; c.stroke();
  c.strokeStyle = gold; c.lineWidth = 5; c.stroke();
  c.restore();
}

function wordsWithin(c: Ctx, words: readonly string[], width: number): string[] {
  const lines: string[] = [];
  let line = '';
  for (const word of words) {
    const joined = line ? `${line} ${word}` : word;
    if (line && c.measureText(joined).width > width) {
      lines.push(line); line = word;
    } else line = joined;
  }
  if (line) lines.push(line);

  // Shift a word or two onto a short ending line when it improves the balance.
  const last = lines.length - 1;
  let before = lines[last - 1] ?? '', after = lines[last] ?? '';
  if (before && after) {
    let split = before.lastIndexOf(' ');
    while (split > 0 && c.measureText(after).width < c.measureText(before).width) {
      const moved = `${before.slice(split + 1)} ${after}`;
      if (c.measureText(moved).width >= Math.min(width, c.measureText(before).width)) break;
      before = before.slice(0, split); after = moved;
      split = before.lastIndexOf(' ');
    }
    lines[last - 1] = before; lines[last] = after;
  }
  return lines;
}

function caption(c: Ctx, area: Area, value: string, size: number, bold: boolean): void {
  const words = value.trim().split(/\s+/);
  if (!words[0]) return;
  const width = area.w - 24, x = area.x + area.w / 2, centre = area.y + area.h / 2;
  c.textAlign = 'center'; c.textBaseline = 'middle';
  c.fillStyle = bold ? '#ffe6b3' : PAPER;
  for (let attempt = 0; attempt < 12; attempt++) {
    c.font = `${bold ? '700' : '500'} ${size}px ${font}`;
    const lines = wordsWithin(c, words, width);
    const step = size * 1.3;
    if (lines.length * step <= area.h && lines.every(line => c.measureText(line).width <= width)) {
      lines.forEach((line, i) => c.fillText(line, x, centre + (i - (lines.length - 1) / 2) * step));
      return;
    }
    size *= .9;
  }
  c.fillText(words.join(' '), x, centre, width);
}

export function drawUnlock(c: Ctx, boxes: Boxes, title: string, copy: string, picture: Picture): void {
  c.save();
  c.fillStyle = '#04111ac7'; c.fillRect(0, 0, VIEW.w, VIEW.h);
  tablet(c, boxes.panel);
  rays(c, boxes.icon);

  const icon = boxes.icon, size = Math.min(icon.w, icon.h);
  const x = icon.x + (icon.w - size) / 2, y = icon.y + (icon.h - size) / 2;
  if (picture.kind === 'mode') modeMedallion(c, x, y, size, true);
  else if (isIconId(picture.id)) drawIcon(c, picture.id, x, y, size);
  else modeMedallion(c, x, y, size, false);

  const titleX = boxes.title.x + boxes.title.w / 2, ruleY = boxes.title.y + boxes.title.h + 14;
  line(c, titleX - 89, ruleY, titleX - 8, ruleY, '#c3aa7589', 1.3);
  disc(c, titleX, ruleY, 2.8, '#e6c388');
  line(c, titleX + 8, ruleY, titleX + 89, ruleY, '#c3aa7589', 1.3);
  caption(c, boxes.title, title, 40, true);
  caption(c, boxes.copy, copy, 32, false);
  c.restore();
}
