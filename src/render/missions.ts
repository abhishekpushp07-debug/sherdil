import { GOLD, NIGHT, PAPER } from './cover.ts';
import { box, text, type Ctx } from './draw.ts';

export function chapter(c: Ctx, name: string, y: number, stars: number): void {
  text(c, name, 32, y, 29, PAPER, 'left', true);
  text(c, '★', 564, y, 27, GOLD, 'center');
  text(c, String(stars) + ' / 30', 688, y, 24, GOLD, 'right', true);
}

export function missionTile(c: Ctx, id: number, name: string, lock: string, stars: number | null) {
  const x = (id - 1) % 2 === 0 ? 28 : 366;
  const row = Math.floor(((id - 1) % 10) / 2);
  const y = (id <= 10 ? 80 : 652) + row * 99;
  const w = 326, h = 90;
  const open = stars !== null;
  box(c, x, y, w, h, open ? '#214554' : '#142e3d', open ? '#588393' : '#233f4c', 12);
  box(c, x + 12, y + 19, 50, 52, open ? GOLD : '#264251', undefined, 9);
  text(c, String(id).padStart(2, '0'), x + 37, y + 45, 23, open ? NIGHT : '#b0c3cf', 'center', true);
  c.font = 'bold 24px system-ui, sans-serif';
  c.textAlign = 'left';
  c.fillStyle = open ? PAPER : '#b8ccd6';
  c.fillText(name, x + 76, y + 30, 236);
  if (open) {
    text(c, '★'.repeat(stars) + '☆'.repeat(3 - stars), x + 76, y + 63, 26, GOLD);
  } else {
    text(c, lock, x + 76, y + 62, 17, '#92afc0');
  }
  return { x, y, w, h };
}
