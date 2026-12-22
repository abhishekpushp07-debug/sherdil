import type { PickupKind } from '../core/types.ts';
import { box, disc, line, PAL, type Ctx } from './primitives.ts';

export type Supply = Exclude<PickupKind, 'josh'>;

export function drawPickupIcon(c: Ctx, kind: Supply, x: number, y: number): void {
  switch (kind) {
    case 'dawai': box(c, x - 12, y - 10, 24, 20, PAL.white, PAL.ink, 4); box(c, x - 3, y - 7, 6, 14, PAL.red); box(c, x - 7, y - 3, 14, 6, PAL.red); break;
    case 'goli': box(c, x - 13, y - 9, 26, 18, PAL.olive, PAL.oliveDark, 3); for (let i = -1; i <= 1; i++) box(c, x + i * 7 - 2, y - 6, 4, 12, '#f1c40f', undefined, 2); break;
    case 'hawai': disc(c, x, y, 16, '#2d86c4', PAL.ink); line(c, x - 9, y, x + 10, y, PAL.white, 4); line(c, x + 1, y - 9, x + 1, y + 9, PAL.white, 3); line(c, x - 8, y - 4, x - 8, y + 4, PAL.white, 2.5); break;
    case 'roshni': disc(c, x, y, 16, '#f5d76e', PAL.ink); for (let i = 0; i < 8; i++) { const a = (i / 8) * Math.PI * 2; line(c, x + Math.cos(a) * 6, y + Math.sin(a) * 6, x + Math.cos(a) * 12, y + Math.sin(a) * 12, PAL.white, 2.5); } break;
    case 'gussa': disc(c, x, y, 16, PAL.red, PAL.ink); c.beginPath(); c.moveTo(x - 6, y + 7); c.quadraticCurveTo(x - 10, y - 4, x, y - 11); c.quadraticCurveTo(x + 2, y - 2, x + 7, y - 5); c.quadraticCurveTo(x + 10, y + 4, x + 5, y + 8); c.closePath(); c.fillStyle = '#f9ca24'; c.fill(); break;
    case 'tiranga': line(c, x - 9, y - 16, x - 9, y + 14, PAL.ink, 3); box(c, x - 8, y - 16, 24, 6, PAL.saffron); box(c, x - 8, y - 10, 24, 6, PAL.white); box(c, x - 8, y - 4, 24, 6, PAL.flagGreen); disc(c, x + 4, y - 7, 2.4, 'rgba(0,0,0,0)', PAL.navy, 1); break;
  }
}
