import type { Box } from '../app/screens.ts';
import { VIEW } from '../core/data/arsenal.ts';
import { GOLD, PAPER } from './cover.ts';
import { drawLocation } from './missions.ts';
import { box, disc, line, type Ctx } from './primitives.ts';

const deep = '#091d2b';
const brass = '#eec483';

export function settingsBackdrop(c: Ctx, campaign?: HTMLImageElement, notice?: Box): void {
  c.save();
  c.imageSmoothingQuality = 'high';
  c.fillStyle = deep;
  c.fillRect(0, 0, VIEW.w, VIEW.h);
  // The two scenes fade to the same dark field behind the options.
  if (campaign && drawLocation(c, campaign, 10, 0, 0, VIEW.w, 400)) {
    drawLocation(c, campaign, 1, 0, 814, VIEW.w, 408);
    const shade = c.createLinearGradient(0, 0, 0, VIEW.h);
    shade.addColorStop(0, '#061522b2');
    shade.addColorStop(.12, '#0b2131ba');
    shade.addColorStop(.31, deep);
    shade.addColorStop(.64, deep);
    shade.addColorStop(.74, '#091d2b12');
    shade.addColorStop(.81, '#08162118');
    shade.addColorStop(.93, '#081621f9');
    shade.addColorStop(1, '#081621');
    c.fillStyle = shade;
    c.fillRect(0, 0, VIEW.w, VIEW.h);
  }
  if (notice) box(c, notice.x, notice.y, notice.w, notice.h, '#071925e8', undefined, 10);
  for (const side of [-1, 1]) {
    c.save();
    c.translate(VIEW.w / 2 + side * 134, 60);
    line(c, side * 16, 0, side * 166, 0, '#dbb87894', 2);
    c.rotate(Math.PI / 4);
    box(c, -6, -6, 12, 12, brass);
    c.restore();
  }
  c.restore();
}

type Row = 'sound' | 'music' | 'vibrate' | 'blood' | 'shake' | 'lang';

function emblem(c: Ctx, action: Row): void {
  c.strokeStyle = c.fillStyle = brass;
  c.lineCap = c.lineJoin = 'round';
  c.lineWidth = 3;
  c.beginPath();
  switch (action) {
    case 'sound':
      c.moveTo(-17,-6); c.lineTo(-9,-6); c.lineTo(1,-15); c.lineTo(1,15);
      c.lineTo(-9,6); c.lineTo(-17,6); c.closePath(); c.fill();
      for (const radius of [10,17]) {
        c.beginPath(); c.arc(0, 0, radius, -.77, .77); c.stroke();
      }
      break;
    case 'music':
      c.moveTo(-7,10); c.lineTo(-7,-11); c.lineTo(13,-15); c.lineTo(13,6); c.stroke();
      line(c, -7, -6, 13, -10, brass, 3);
      disc(c, -11, 10, 6, brass);
      disc(c, 9, 6, 6, brass);
      break;
    case 'vibrate':
      box(c, -9, -16, 18, 32, 'transparent', brass, 4);
      for (const s of [-1,1]) {
        line(c, s*15, -9, s*15, 9, brass, 3);
        line(c, s*21, -5, s*21, 5, brass, 2);
      }
      break;
    case 'blood':
      c.moveTo(0,-18); c.bezierCurveTo(-4,-10,-13,-2,-13,5);
      c.bezierCurveTo(-13,22,13,22,13,5); c.bezierCurveTo(13,-2,4,-10,0,-18); c.stroke();
      c.beginPath(); c.arc(0, 5, 6, 1.8, 3); c.stroke();
      break;
    case 'shake':
      box(c, -11, -9, 22, 18, 'transparent', brass, 3);
      for (const side of [-1,1]) {
        line(c, side*16, -6, side*21, 0, brass, 3);
        line(c, side*21, 0, side*16, 6, brass, 3);
      }
      break;
    case 'lang':
      c.arc(0,0,17,0,Math.PI*2); c.stroke();
      c.beginPath(); c.ellipse(0,0,7,17,0,0,Math.PI*2); c.stroke();
      line(c, -17, 0, 17, 0, brass, 3);
  }
}

export function settingsRow(c: Ctx, area: Box, action: Row, label: string, on: boolean, scale: number): void {
  const { x, y, w, h } = area;
  c.save();
  c.translate(x + w/2, y + h/2);
  c.scale(scale, scale);
  c.translate(-w/2, 0);
  const panel = c.createLinearGradient(0, -h/2, 0, h/2);
  panel.addColorStop(0, '#214051');
  panel.addColorStop(1, '#172f40');
  c.beginPath(); c.roundRect(1, 1-h/2, w-2, h-2, 14);
  c.fillStyle = panel; c.fill();
  c.strokeStyle = '#456074'; c.lineWidth = 2; c.stroke();
  c.save();
  c.translate(48, 0);
  emblem(c, action);
  c.restore();
  line(c, 89, -20, 89, 20, '#526c79', 2);
  c.textBaseline = 'middle';
  c.textAlign = 'left';
  c.fillStyle = PAPER;
  c.font = '600 31px system-ui, "Noto Sans Devanagari", sans-serif';
  c.fillText(label, 112, 0, w - 242);

  c.translate(w - 67, 0);
  if (action === 'lang') {
    for (let i = 0; i < 2; i++) {
      c.rotate(Math.PI);
      c.beginPath();
      c.arc(0, 0, 17, Math.PI + .26, Math.PI * 2 - .19);
      c.strokeStyle = GOLD; c.lineWidth = 4; c.stroke();
      line(c, 17, -3, 8, -10, GOLD, 4);
      line(c, 17, -3, 21, -13, GOLD, 4);
    }
  } else {
    box(c, -42, -22, 84, 44, on ? GOLD : '#0b1d29', on ? '#ffda98' : '#748c9a', 22);
    const center = on ? 20 : -20;
    disc(c, center, 0, 17, on ? deep : '#b3c4cb');
    if (on) {
      line(c, center-8, 0, center-2, 6, GOLD, 4);
      line(c, center-2, 6, center+8, -6, GOLD, 4);
    } else line(c, center-7, 0, center+7, 0, deep, 4);
  }
  c.restore();
}
