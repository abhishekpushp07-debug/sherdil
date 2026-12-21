import type { MissionDef, Rect, Vec } from '../core/types.ts';
import { box, disc, line, text, type Ctx } from './draw.ts';

type Projection = { bounds: Rect; project(point: Vec): Vec };

export function drawTerrain(c: Ctx, m: MissionDef, { bounds, project }: Projection): void {
  const { x, y, w, h } = bounds;
  box(c, 36, 331, 272, 384, '#112c3a', '#325566', 14);
  c.save();
  c.beginPath();
  c.rect(36, 331, 272, 384);
  c.clip();
  for (let i = 1; i < 10; i++) line(c, 36 + i * 27.2, 331, 36 + i * 27.2, 715, '#1c3948', 1);
  for (let i = 1; i < 14; i++) line(c, 36, 331 + i * 27.4, 308, 331 + i * 27.4, '#1c3948', 1);
  box(c, x, y, w, h, '#395e6c', '#87afba');
  c.clip();
  for (const obstacle of m.obstacles) {
    const p = project(obstacle.pos);
    const r = Math.max(1.5, obstacle.r * w / m.size.w);
    if (obstacle.kind === 'rock' || obstacle.kind === 'ice') {
      disc(c, p.x, p.y, r, obstacle.kind === 'ice' ? '#b4e7f5' : '#1a3645');
    } else {
      box(c, p.x - r, p.y - 0.6 * r, 2 * r, 1.2 * r, '#9fbac0');
    }
  }
  if (m.objective.kind === 'hold') {
    const zone = m.objective.zone;
    const corner = project(zone);
    box(c, corner.x, corner.y, w * zone.w / m.size.w, h * zone.h / m.size.h, '#76d6b055', '#91e1bf');
  }
  c.restore();
}

export function drawPin(c: Ctx, at: Vec, start: boolean, order?: number): void {
  const { x, y } = at;
  const ink = '#081923';
  if (start) {
    disc(c, x, y, 11, '#ffbf58', ink, 3);
    disc(c, x, y, 4, ink);
    return;
  }
  // At the rescue base the start circle and the objective diamond share a center.
  c.save();
  c.translate(x, y);
  c.rotate(Math.PI / 4);
  box(c, -14, -14, 28, 28, '#97f2e5', ink, 3);
  c.restore();
  if (order) text(c, String(order), x, y, 20, ink, 'center', true);
}

export function drawLegend(c: Ctx, start: string, goal: string | null): void {
  drawPin(c, { x: 355, y: 683 }, true);
  text(c, start, 379, 683, 23, '#d7e9ec');
  if (goal) {
    drawPin(c, { x: 547, y: 683 }, false);
    text(c, goal, 576, 683, 23, '#d7e9ec');
  }
}
