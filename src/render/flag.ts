import { FLAG_POLE_X, flagBands, flagPose, GROUND_Y, poleTop, soldierPoint } from '../app/endings.ts';
import { NIGHT } from './cover.ts';
import { box, disc, hash, line, PAL, type Ctx } from './primitives.ts';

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

function raise(c: Ctx, t: number): void {
  const y = poleTop(t);
  if (y >= GROUND_Y) return;
  const x = FLAG_POLE_X;
  line(c, x, GROUND_Y, x, y, '#717880', 5);
  line(c, x - 1, GROUND_Y, x - 1, y, '#dcded7', 1.5);
  disc(c, x, y, 3.5, '#d2ad64');
  const bands = flagBands(t);
  if (!bands.length) return;
  const ink = { saffron: PAL.saffron, white: PAL.white, green: PAL.flagGreen };
  for (const band of bands) {
    c.fillStyle = ink[band.colour];
    c.fillRect(band.x, band.y, band.w, band.h);
  }
  const centre = bands[1]!;
  const cx = centre.x + centre.w / 2, cy = centre.y + centre.h / 2, r = centre.h * .43;
  disc(c, cx, cy, r, PAL.white, PAL.navy, r * .09);
  disc(c, cx, cy, r * .17, PAL.navy);
  for (let i = 0; i < 24; i++) {
    const a = Math.PI * i / 12;
    line(c, cx, cy, cx + r * Math.cos(a), cy + r * Math.sin(a), PAL.navy, r * .052);
  }
}

function snow(c: Ctx, t: number): void {
  const opacity = 1 - flagPose(t).cloth;
  if (!opacity) return;
  c.save();
  const alpha = c.globalAlpha * opacity;
  for (let i = 0; i < 115; i++) {
    // Independent start positions avoid the marching rows produced by a common stride.
    const depth = hash(i, 1), speed = 37 + depth * 78;
    const phase = t * (1.1 + hash(i, 2)) + hash(i, 3) * 6.28;
    const drift = speed * .31 * t + 6 * Math.sin(phase);
    const x = 28 + (hash(i, 4) * 664 + drift + 664) % 664;
    const y = 150 + (hash(i, 5) * 780 + speed * t) % 780;
    // Start clearing the flag area a little before the hoist to avoid a sudden cut.
    const gap = Math.max(349 - x, x - 603, 225 - y, y - 571);
    const clear = Math.max(0, Math.min(1, Math.max((3 - t) * 2, gap / 30)));
    if (!clear) continue;
    c.globalAlpha = alpha * (.34 + depth * .5) * clear;
    line(c, x, y, x + depth * .85 + .27 * Math.cos(phase), y + speed * .027, '#f5faff', .64 + depth * .99);
  }
  c.restore();
}

export function drawFlagScene(c: Ctx, t: number, art?: RidgeArt, live?: PeakView): void {
  c.save();
  box(c, 0, 0, 720, 1280, NIGHT);
  c.beginPath();
  c.rect(40, 160, 640, 760);
  c.clip();
  if (!live?.(c, t) && art) {
    climb(c, t, art);
    raise(c, t);
  }
  snow(c, t);
  c.restore();
}
