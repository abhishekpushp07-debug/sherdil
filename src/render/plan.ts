import { ENEMIES } from '../core/data/enemies.ts';
import { STOP_R } from '../core/goals.ts';
import type { MissionDef } from '../core/types.ts';
import { PAL, box, disc, drawEnemy, drawObstacle, drawPickup, drawSoldier, line, text, type Ctx } from './draw.ts';

type Area = { x: number; y: number; w: number; h: number };

/** Tall maps read from the bottom left to the top right. */
export function drawPlan(c: Ctx, m: MissionDef, area: Area, labels: boolean): void {
  const chunk = Math.min(m.size.h, 3200);
  const cols = Math.ceil(m.size.h / chunk);
  const s = Math.min(area.h / chunk, area.w / (cols * m.size.w + (cols - 1) * 120));
  // Printed figures snap each column and gutter to whole pixels.
  const pixels = (length: number) => labels ? Math.round(length * s) : length * s;
  const cw = pixels(m.size.w), ch = pixels(chunk), gap = pixels(120);
  const left = area.x + (area.w - cols * cw - (cols - 1) * gap) / 2;
  const top = area.y + (area.h - ch) / 2;
  c.save();
  for (let col = 0; col < cols; col++) {
    const y1 = m.size.h - col * chunk, y0 = y1 - chunk; // column 0 holds the bottom of the map (the start)
    c.save();
    c.translate(left + col * (cw + gap), top); c.beginPath(); c.rect(0, 0, cw, ch); c.clip();
    c.scale(s, s); c.translate(0, -y0);
    box(c, 0, 0, m.size.w, m.size.h, PAL.snow);
    for (let gy = 0; gy <= m.size.h; gy += 500) {
      line(c, 0, gy, m.size.w, gy, '#c9d4de', 2 / s);
      if (labels) text(c, String(gy), 8 / s, gy + 12 / s, 13 / s, '#7b8a99');
    }
    for (let gx = 500; gx < m.size.w; gx += 500) line(c, gx, 0, gx, m.size.h, '#c9d4de', 2 / s);
    const o = m.objective;
    if (o.kind === 'hold') { c.lineWidth = 5 / s; c.strokeStyle = PAL.green; c.strokeRect(o.zone.x, o.zone.y, o.zone.w, o.zone.h); }
    if (o.kind === 'deliver') o.stops.forEach((p, i) => { disc(c, p.x, p.y, STOP_R, 'rgba(39,174,96,0.18)', PAL.green, 4 / s); text(c, String(i + 1), p.x, p.y, 40, PAL.green, 'center', true); });
    if (o.kind === 'rescue') { disc(c, o.base.x, o.base.y, 50, 'rgba(39,174,96,0.2)', PAL.green, 4 / s); o.casualties.forEach((p, i) => { disc(c, p.x, p.y, STOP_R, 'rgba(214,48,49,0.15)', PAL.red, 4 / s); text(c, `C${i + 1}`, p.x, p.y, 36, PAL.red, 'center', true); }); }
    if (o.kind === 'climb') line(c, 0, o.summitY, m.size.w, o.summitY, PAL.green, 8 / s);
    for (const ob of m.obstacles) drawObstacle(c, ob.kind, ob.pos.x, ob.pos.y, ob.r);
    for (const b of m.boxes) drawPickup(c, b.kind, b.pos.x, b.pos.y, 0);
    for (const p of m.placed) {
      const a = ENEMIES[p.kind].attack;
      if (a.kind === 'mg') { c.beginPath(); c.moveTo(p.pos.x, p.pos.y); c.arc(p.pos.x, p.pos.y, a.range, p.facing - a.arc, p.facing + a.arc); c.closePath(); c.fillStyle = 'rgba(214,48,49,0.10)'; c.fill(); }
      drawEnemy(c, p.kind, p.pos.x, p.pos.y, p.facing, 1, false, false);
    }
    disc(c, m.start.x, m.start.y, 34, 'rgba(79,107,58,0.25)', PAL.olive, 4 / s);
    drawSoldier(c, m.start.x, m.start.y, -Math.PI / 2, null, false);
    c.restore();
    c.lineWidth = 2; c.strokeStyle = PAL.ink; c.strokeRect(left + col * (cw + gap), top, cw, ch);
  }
  c.restore();
}
