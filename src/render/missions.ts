import { GOLD, NIGHT, PAPER } from './cover.ts';
import { box, line, text, type Ctx } from './primitives.ts';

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

export function missionTile(c: Ctx, id: number, name: string, lock: string, stars: number | null, atlas: HTMLImageElement) {
  const x = (id - 1) % 2 === 0 ? 28 : 366;
  const row = Math.floor(((id - 1) % 10) / 2);
  const y = (id <= 10 ? 80 : 652) + row * 99;
  const w = 326, h = 90;
  const open = stars !== null;
  c.save();
  box(c, x, y, w, h, '#112735', undefined, 10);
  c.clip();
  c.globalAlpha = open ? 1 : .58;
  drawLocation(c, atlas, id, x + 127, y, 199, h);
  c.globalAlpha = 1;
  const shade = c.createLinearGradient(x, y, x + w, y);
  shade.addColorStop(0, open ? '#1c3b4b' : '#152d3b');
  shade.addColorStop(.4, '#0e2431');
  shade.addColorStop(.72, '#081e2cae');
  shade.addColorStop(1, '#0716210a');
  c.fillStyle = shade;
  c.fillRect(x, y, w, h);
  text(c, String(id).padStart(2, '0'), x + 32, y + 45, 25, open ? GOLD : '#91acbb', 'center', true);
  line(c, x + 59, y + 23, x + 59, y + 67, open ? '#b09f78' : '#385464', 2);
  c.textAlign = 'left';
  c.textBaseline = 'middle';
  c.shadowColor = '#040f19';
  c.shadowBlur = 4;
  c.shadowOffsetY = 1;
  c.font = '700 24px system-ui, sans-serif';
  c.fillStyle = open ? PAPER : '#d0e0e8';
  c.fillText(name, x + 73, y + 30, 232);
  if (open) {
    text(c, '★'.repeat(stars) + '☆'.repeat(3 - stars), x + 73, y + 63, 25, GOLD);
  } else {
    c.fillStyle = '#a8c1ce';
    c.font = '500 17px system-ui, sans-serif';
    c.fillText(lock, x + 73, y + 63, 218);
  }
  c.restore();
  box(c, x, y, w, h, 'transparent', open ? '#72909a' : '#294350', 10);
  return { x, y, w, h };
}
