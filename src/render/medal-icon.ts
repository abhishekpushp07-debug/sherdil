import { box, disc, line, type Ctx } from './primitives.ts';

export type MedalFamily = 'star' | 'target' | 'shield' | 'weapon' | 'squad' | 'clock' | 'calendar';

const star = Array.from({ length: 10 }, (_, i) => {
  const angle = (i / 5 - 0.5) * Math.PI;
  const radius = i % 2 === 0 ? 15 : 6.5;
  return [radius * Math.cos(angle), radius * Math.sin(angle)] as const;
});
const shield = [[-11, -11], [0, -14], [11, -11], [10, 3], [6, 9], [0, 14], [-6, 9], [-10, 3]] as const;

function outline(c: Ctx, points: readonly (readonly [number, number])[], ink: string): void {
  for (const [i, from] of points.entries()) {
    const to = points[(i + 1) % points.length]!;
    line(c, from[0], from[1], to[0], to[1], ink, 2.2);
  }
}

export function drawMedalIcon(c: Ctx, x: number, y: number, family: MedalFamily, earned: boolean): void {
  const ink = earned ? '#f8d79a' : '#bacbd0';
  const rim = earned ? '#b58d55' : '#668391';
  c.save();
  c.translate(x, y);
  disc(c, 0, 2, 25, '#0a1b26');
  disc(c, 0, 0, 25, earned ? '#503d26' : '#2d4957', rim, 1.5);
  disc(c, 0, 0, 21.5, earned ? '#3e3022' : '#223945', rim, 1);

  switch (family) {
    case 'star':
      outline(c, star, ink);
      disc(c, 0, 0, 2.8, ink);
      break;
    case 'target':
      disc(c, 0, 0, 12, 'transparent', ink, 2.1);
      disc(c, 0, 0, 6.5, 'transparent', ink, 1.8);
      disc(c, 0, 0, 2.8, ink);
      line(c, 8, -8, 14, -14, ink, 2.2);
      break;
    case 'shield':
      outline(c, shield, ink);
      line(c, 0, -7, 0, 6, ink, 2.2);
      line(c, -4, -0.5, 4, -0.5, ink, 2.2);
      break;
    case 'weapon':
      box(c, -7, -5, 16, 7, ink, undefined, 1.5);
      line(c, 8, -2, 15, -2, ink, 3);
      line(c, -8, -2, -15, 4, ink, 4);
      line(c, 1, 2, -1, 7, ink, 3);
      break;
    case 'squad':
      for (const dx of [-10, 10]) {
        disc(c, dx, -3, 3.6, ink);
        box(c, dx - 4, 2, 8, 7, ink, undefined, 2.5);
      }
      disc(c, 0, -7, 4.2, ink);
      box(c, -5, -1, 10, 13, ink, undefined, 3.5);
      break;
    case 'clock':
      disc(c, 0, 0, 12, 'transparent', ink, 2.2);
      line(c, 0, -7, 0, 0, ink, 2.5);
      line(c, 0, 0, 6, 3, ink, 2.5);
      break;
    case 'calendar':
      box(c, -11, -9, 22, 20, 'transparent', ink, 2.5);
      for (const dx of [-6, 6]) line(c, dx, -12, dx, -6, ink, 2.3);
      line(c, -10, -3, 10, -3, ink, 2);
      for (const dx of [-6, 0, 6]) {
        disc(c, dx, 1, 1.25, ink);
        disc(c, dx, 6, 1.25, ink);
      }
      break;
  }
  c.restore();
}
