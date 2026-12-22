import { GOLD, NIGHT, PAPER } from './cover.ts';
import { box, text, type Ctx } from './primitives.ts';

// The five rows of original artwork vary slightly in height. Keep the seams out
// of the filtered image, including at the larger briefing scale.
const rows = [0, 210, 408, 609, 806, 992];
export function locationFrame(id: number) {
  if (!Number.isInteger(id) || id < 1 || id > 20) return null;
  const index = id - 1, row = Math.floor(index / 4);
  const left = Math.round(index % 4 * 396.5);
  return { x: left + 4, y: rows[row]! + 4, w: 388, h: rows[row + 1]! - rows[row]! - 8 };
}

export function drawLocation(c: Ctx, atlas: HTMLImageElement, id: number, x: number, y: number, w: number, h: number): boolean {
  const frame = locationFrame(id);
  if (!frame || frame.x + frame.w > atlas.naturalWidth || frame.y + frame.h > atlas.naturalHeight) return false;
  const scale = Math.max(w / frame.w, h / frame.h);
  const sw = w / scale, sh = h / scale;
  c.drawImage(atlas, frame.x + (frame.w - sw) / 2, frame.y + (frame.h - sh) / 2, sw, sh, x, y, w, h);
  return true;
}

export function briefingView(c: Ctx, atlas: HTMLImageElement, id: number): void {
  box(c, 0, 0, 720, 1280, NIGHT);
  c.save();
  c.imageSmoothingQuality = 'high';
  drawLocation(c, atlas, id, 0, 0, 720, 325);
  const shade = c.createLinearGradient(0, 0, 0, 325);
  shade.addColorStop(0, '#05132064');
  shade.addColorStop(.36, '#0513209e');
  shade.addColorStop(.66, '#091b29e6');
  shade.addColorStop(1, NIGHT);
  c.fillStyle = shade;
  c.fillRect(0, 0, 720, 326);
  c.restore();
}

export function chapter(c: Ctx, name: string, y: number, stars: number): void {
  text(c, name, 32, y, 29, PAPER, 'left', true);
  text(c, '★', 564, y, 27, GOLD, 'center');
  text(c, String(stars) + ' / 30', 688, y, 24, GOLD, 'right', true);
}
