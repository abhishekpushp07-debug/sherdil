import type { Box } from '../app/screens.ts';
import { GOLD, NIGHT, PAPER } from './cover.ts';
import { box, disc, line, type Ctx } from './primitives.ts';

const brass = '#f4ca85';
const steel = '#a9bfcb';

// Local coordinates start at the left centre of the design box.
function plate(c: Ctx, w: number, h: number, cut: number, top: string, bottom: string, trim: string): void {
  const edge = h / 2 - 1;
  const paint = c.createLinearGradient(0, -edge, 0, edge);
  paint.addColorStop(0, top);
  paint.addColorStop(1, bottom);
  c.beginPath();
  c.moveTo(1, cut - edge); c.lineTo(1 + cut, -edge);
  c.lineTo(w - 1, -edge); c.lineTo(w - 1, edge - cut);
  c.lineTo(w - 1 - cut, edge); c.lineTo(1, edge); c.closePath();
  c.fillStyle = paint; c.fill();
  c.lineWidth = 2; c.strokeStyle = trim; c.stroke();
}

function labelAt(c: Ctx, label: string, x: number, y: number, width: number, size: number, ink: string): void {
  const font = (px: number) => `700 ${px}px system-ui, "Noto Sans Devanagari", sans-serif`;
  c.font = font(size);
  const measured = c.measureText(label).width;
  if (measured > width) c.font = font(size * width / measured);
  c.fillStyle = ink; c.textAlign = 'center'; c.textBaseline = 'middle';
  c.fillText(label, x, y, width);
}

function star(c: Ctx, radius: number, ink: string): void {
  c.beginPath();
  for (let i = 0; i < 10; i++) {
    const angle = i * Math.PI / 5;
    const r = i % 2 ? radius * .49 : radius;
    c.lineTo(Math.sin(angle) * r, -Math.cos(angle) * r);
  }
  c.closePath(); c.fillStyle = ink; c.fill();
}

function insignia(c: Ctx, key: string, ink: string): void {
  c.lineWidth = 3.6; c.lineJoin = c.lineCap = 'round';
  c.fillStyle = c.strokeStyle = ink;
  c.beginPath();
  switch (key) {
    case 'menu.missions':
      c.moveTo(-31, 21); c.lineTo(-11, -8); c.lineTo(-5, 0); c.lineTo(7, -17);
      c.lineTo(32, 21); c.closePath(); c.fill();
      c.beginPath(); c.moveTo(7, -15); c.lineTo(7, -30); c.lineTo(23, -25); c.lineTo(7, -21); c.fill(); c.stroke();
      c.beginPath(); c.moveTo(-1, 2); c.lineTo(7, -10); c.lineTo(17, 5);
      c.lineTo(9, 1); c.lineTo(6, 5); c.lineTo(3, 1); c.fillStyle = GOLD; c.fill();
      break;
    case 'menu.endless':
      c.moveTo(0, 0); c.bezierCurveTo(-31, -45, -31, 45, 0, 0);
      c.bezierCurveTo(31, -45, 31, 45, 0, 0); c.lineWidth = 5; c.stroke();
      break;
    case 'menu.shop':
      c.moveTo(-16, -8); c.lineTo(16, -8); c.lineTo(19, 18); c.lineTo(-19, 18); c.closePath(); c.stroke();
      c.beginPath(); c.arc(0, -11, 8, Math.PI, 0); c.lineTo(8, -3); c.moveTo(-8, -11); c.lineTo(-8, -3); c.stroke();
      line(c, -11, 10, 11, 10, ink, 3);
      break;
    case 'menu.medals':
      c.moveTo(-5, -5); c.lineTo(-17, -20); c.lineTo(-6, -20); c.lineTo(4, -7);
      c.moveTo(1, -17); c.lineTo(4, -20); c.lineTo(16, -20); c.lineTo(7, -8); c.fill();
      c.translate(0, 8); disc(c, 0, 0, 13, 'transparent', ink, 3.5); star(c, 8, ink);
      break;
    case 'menu.records':
      c.fillRect(-18, -4, 9, 20); c.fillRect(-5, -18, 10, 34); c.fillRect(9, 3, 9, 13);
      break;
    case 'menu.daily':
      c.rect(-16, 0, 32, 18); c.rect(-19, -9, 38, 9); c.stroke();
      c.beginPath(); c.moveTo(0, 18); c.lineTo(0, -9); c.bezierCurveTo(-2, -27, -27, -19, 0, -9);
      c.bezierCurveTo(2, -27, 27, -19, 0, -9); c.stroke();
      break;
    case 'menu.settings':
      disc(c, 0, 0, 13, 'transparent', ink, 5);
      c.fillStyle = ink;
      for (let i = 0; i < 8; i++) { c.rotate(Math.PI / 4); c.fillRect(-3.5, -20, 7, 7); }
      disc(c, 0, 0, 4, ink);
  }
}

export function homeButton(c: Ctx, area: Box, key: string, label: string, locked: boolean, pressScale: number): void {
  const { x, y, w, h } = area;
  const primary = key === 'menu.missions', mode = primary || key === 'menu.endless';
  const settings = key === 'menu.settings';
  c.save();
  c.translate(x + w / 2, y + h / 2);
  c.scale(pressScale, pressScale);
  c.translate(-w / 2, 0);
  if (primary) {
    plate(c, w, h, 21, '#ffe1a1', '#efa640', '#ffe3a9');
    line(c, 24, 4 - h / 2, w - 5, 4 - h / 2, '#fff1c0', 3);
    line(c, 4, h / 2 - 4, w - 24, h / 2 - 4, '#bf7b37', 4);
  } else if (!settings) {
    if (locked) plate(c, w, h, 14, '#192f3d', '#132633', '#334b59');
    else plate(c, w, h, 14, '#234355', '#142d3d', mode ? '#bf9d67' : '#476579');
  }
  if (!mode && !settings) {
    c.beginPath();
    c.moveTo(2, 16 - h / 2); c.lineTo(16, 2 - h / 2); c.lineTo(86, 2 - h / 2);
    c.lineTo(73, h / 2 - 2); c.lineTo(2, h / 2 - 2); c.closePath();
    c.fillStyle = '#071e2f70'; c.fill();
  }
  const ink = primary ? NIGHT : locked ? steel : brass;
  c.save();
  c.translate(mode ? 60 : settings ? 24 : 40, 0);
  insignia(c, key, ink);
  c.restore();
  if (mode) {
    labelAt(c, label, w / 2, 0, w - 178, primary ? 48 : 36, primary ? NIGHT : locked ? steel : PAPER);
    c.translate(w - 55, 0);
    if (locked) {
      c.beginPath(); c.arc(0, -5, 10, Math.PI, 0); c.strokeStyle = ink; c.lineWidth = 4; c.stroke();
      box(c, -15, -6, 30, 24, ink, undefined, 4);
      disc(c, 0, 4, 3.5, NIGHT); line(c, 0, 5, 0, 11, NIGHT, 3);
    } else {
      c.lineJoin = c.lineCap = 'round'; c.strokeStyle = ink; c.lineWidth = 5;
      for (const start of [-16, 0]) {
        c.beginPath(); c.moveTo(start, -14); c.lineTo(start + 12, 0); c.lineTo(start, 14); c.stroke();
      }
    }
  } else if (settings) labelAt(c, label, w / 2 + 28, 0, w - 72, 30, '#c5d4da');
  else labelAt(c, label, w / 2 + 39, 0, w - 109, 32, PAPER);
  c.restore();
}

export function homeBar(c: Ctx, area: Box, key: 'coins' | 'stars', caption: string, fill: number): void {
  const { x, y, w, h } = area;
  c.save();
  c.translate(x, y + h / 2);
  plate(c, w, h, 10, '#05121df0', '#112534eb', '#71828a');
  const stars = key === 'stars';
  labelAt(c, caption, w / 2 + 32, stars ? -4 : 0, w - 100, 31, PAPER);
  if (stars) {
    const length = w - 112;
    box(c, 88, 17, length, 5, '#46606e');
    box(c, 88, 17, length * Math.min(1, Math.max(0, fill)), 5, GOLD);
  }
  line(c, 67, -15, 67, 15, '#536674', 2);
  c.translate(34, 0);
  if (stars) {
    c.translate(0, 3); star(c, 23, '#ad6c2d'); c.translate(0, -3); star(c, 23, GOLD);
    c.beginPath(); c.moveTo(0, -22); c.lineTo(0, 0); c.lineTo(-21, -7); c.lineTo(-6, -9);
    c.fillStyle = '#ffe7a3'; c.fill();
  } else {
    disc(c, 0, 2, 20, '#a15e20');
    disc(c, 0, 0, 19, GOLD, '#ffe6a4', 2);
    disc(c, 0, 0, 14, '#efaa41', '#ac6524', 2);
    c.rotate(Math.PI / 4); box(c, -6, -6, 12, 12, '#ffe8aa');
  }
  c.restore();
}
