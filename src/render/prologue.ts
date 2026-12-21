import { GOLD, NIGHT, PAPER } from './cover.ts';
import { box, line, text, type Ctx } from './primitives.ts';
import { STILL_KEYS, drawStill } from './stills.ts';

// Six cinematic stills share one offline texture. Inset each frame so filtering
// at the atlas seams cannot pull in a strip from the neighbouring still.
export function drawPrologue(c: Ctx, image: HTMLImageElement, page: number, title: string): void {
  const key = STILL_KEYS[page - 1];
  if (!key || page < 1 || page > 6) return;
  c.save();
  box(c, 0, 0, 720, 1280, NIGHT);
  if (image.naturalWidth && image.naturalHeight) {
    const w = image.naturalWidth / 3, h = image.naturalHeight / 2;
    const x = (page - 1) % 3 * w, y = page > 3 ? h : 0;
    c.imageSmoothingQuality = 'high';
    c.drawImage(image, x + 3, y + 3, w - 6, h - 6, 0, 142, 720, 584);
  } else if (image.complete) {
    c.save();
    c.translate(0, 142);
    c.scale(720 / 640, 584 / 520);
    drawStill(c, key);
    c.restore();
  }
  const shade = c.createLinearGradient(0, 510, 0, 724);
  shade.addColorStop(0, '#0b1d2900');
  shade.addColorStop(.66, '#0b1d2940');
  shade.addColorStop(1, NIGHT);
  c.fillStyle = shade;
  c.fillRect(0, 510, 720, 220);
  text(c, title, 360, 73, 27, PAPER, 'center', true);
  for (let i = 0; i < 6; i++) {
    const x = 253 + i * 37;
    line(c, x, 722, x + 29, 722, i < page ? GOLD : '#426173', 4);
  }
  text(c, `${page} / 6`, 360, 984, 22, '#aac2ce', 'center');
  c.restore();
}
