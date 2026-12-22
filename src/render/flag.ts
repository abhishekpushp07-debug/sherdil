import { soldierPoint } from '../app/endings.ts';
import { NIGHT } from './cover.ts';
import { box, type Ctx } from './primitives.ts';

export type RidgeArt = { ridge: HTMLImageElement; climb: HTMLImageElement };
export type PeakView = (c: Ctx, t: number) => boolean;

// Phones that lose WebGL can continue the scene at the same timestamp.
// The 56 poses come from the live solver and keep their original projection.
function climb(c: Ctx, t: number, art: RidgeArt): void {
  if (!(art.ridge.width && art.climb.width)) return;
  c.drawImage(art.ridge, 40, 160, 640, 760);
  const i = Math.max(0, Math.min(55, Math.round(t * 10)));
  const { x, y } = soldierPoint(t);
  c.save();
  c.translate(x, y);
  c.transform(1, .35, -.35, 1, 0, -2);
  c.scale(1, .24);
  const shadow = c.createRadialGradient(0, 0, 0, 0, 0, 35);
  shadow.addColorStop(0, '#25344e9c');
  shadow.addColorStop(1, '#25344e00');
  c.fillStyle = shadow;
  c.fillRect(-35, -35, 70, 70);
  c.restore();
  c.drawImage(art.climb, i % 7 * 152, Math.floor(i / 7) * 344, 152, 344, x - 76, y - 312, 152, 344);
}

export function drawFlagScene(c: Ctx, t: number, art?: RidgeArt, live?: PeakView): void {
  c.save();
  box(c, 0, 0, 720, 1280, NIGHT);
  c.beginPath();
  c.rect(40, 160, 640, 760);
  c.clip();
  if (!live?.(c, t) && art) climb(c, t, art);
  c.restore();
}
