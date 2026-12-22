import { ENEMIES } from '../core/data/enemies.ts';
import { STOP_R } from '../core/goals.ts';
import type { MissionDef } from '../core/types.ts';
import { PAL, box, disc, drawEnemy, drawObstacle, drawPickup, drawSoldier, line, text, type Ctx } from './draw.ts';

type Area = { x: number; y: number; w: number; h: number };

export function planFit(size: MissionDef['size'], boxW: number, boxH: number, print = false) {
  const chunk = Math.min(size.h, 3200);
  const columns = Math.ceil(size.h / chunk);
  // The book adds its own margins. On screen the two-pixel frame must fit inside the panel.
  const border = print ? 0 : 2;
  const scale = Math.min((boxH - border) / chunk, (boxW - border) / (columns * size.w + (columns - 1) * 120));
  const pixels = (length: number) => print ? Math.round(length * scale) : length * scale;
  const columnWidth = pixels(size.w), columnHeight = pixels(chunk), gap = pixels(120);
  const left = (boxW - columns * columnWidth - (columns - 1) * gap) / 2;
  const top = (boxH - columnHeight) / 2;
  return { chunk, columns, scale, columnWidth, columnHeight, gap, left, top };
}

/** Tall maps read from the bottom left to the top right. */
export function drawPlan(c: Ctx, m: MissionDef, area: Area, labels: boolean): void {
  const fit = planFit(m.size, area.w, area.h, labels);
  const { chunk, columns: cols, scale: s, columnWidth: cw, columnHeight: ch, gap } = fit;
  const left = area.x + fit.left, top = area.y + fit.top;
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

function makePlanCanvas(width: number, height: number): HTMLCanvasElement {
  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  return canvas;
}

const maximumPlans = 64;

export function planCache(makeCanvas = makePlanCanvas) {
  const plans = new Map<number, HTMLCanvasElement>();
  function get(mission: MissionDef): HTMLCanvasElement {
    const cached = plans.get(mission.id);
    if (cached) return cached;
    const canvas = makeCanvas(500, 560);
    const c = canvas.getContext('2d');
    if (!c) throw new Error('Missing 2D context for mission plan');
    drawPlan(c, mission, { x: 0, y: 0, w: canvas.width, h: canvas.height }, false);
    if (plans.size >= maximumPlans) {
      const oldest = plans.keys().next();
      if (!oldest.done) plans.delete(oldest.value);
    }
    plans.set(mission.id, canvas);
    return canvas;
  }
  return { get };
}
