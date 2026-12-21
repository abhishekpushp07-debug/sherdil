import { GOLD, NIGHT } from './cover.ts';
import { box, disc, drawEnemy, drawSoldier, hash, line, PAL, type Ctx } from './draw.ts';

type Lesson = 'tut.move';

const WIDTH = 620;
const HEIGHT = 360;
const TRAIL = '#365e75';

function snow(c: Ctx): void {
  const wash = c.createLinearGradient(0, 0, 0, HEIGHT);
  wash.addColorStop(0, '#f9fcfd');
  wash.addColorStop(1, PAL.snowDeep);
  c.fillStyle = wash;
  c.fillRect(0, 0, WIDTH, HEIGHT);

  c.beginPath();
  c.moveTo(0, 100);
  c.bezierCurveTo(125, 30, 224, 151, 359, 88);
  c.bezierCurveTo(454, 45, 541, 71, WIDTH, 34);
  c.lineTo(WIDTH, 0);
  c.lineTo(0, 0);
  c.closePath();
  c.fillStyle = '#ffffffab';
  c.fill();

  for (let i = 0; i < 36; i++) {
    const x = 19 + hash(i, 12) * 578;
    const y = 16 + hash(i, 22) * 328;
    line(c, x, y, x + 2 + hash(i, 32) * 9, y - 1, i % 3 === 0 ? '#b7c8d3' : '#ffffffb8', 2);
  }
}

function soldier(c: Ctx, x: number, y: number, face = 0): void {
  c.save();
  c.translate(x, y);
  c.scale(2.3, 2.3);
  drawSoldier(c, 0, 0, face, null, false);
  c.restore();
}

function arrowHead(c: Ctx, x: number, y: number, angle: number, ink: string): void {
  c.save();
  c.translate(x, y);
  c.rotate(angle);
  line(c, -16, -12, 0, 0, ink, 5);
  line(c, 0, 0, -16, 12, ink, 5);
  c.restore();
}

function movement(c: Ctx): void {
  disc(c, 112, 252, 54, NIGHT, GOLD, 3);
  disc(c, 112, 252, 38, '#193646', '#45677a', 2);
  line(c, 112, 252, 133, 233, '#45677a', 7);
  disc(c, 133, 233, 20, GOLD, NIGHT, 3);
  disc(c, 133, 233, 8, '#ffe6ae');

  c.setLineDash([7, 11]);
  line(c, 183, 234, 286, 158, TRAIL, 5);
  c.setLineDash([]);
  arrowHead(c, 286, 158, -0.64, TRAIL);

  soldier(c, 334, 143);
  c.save();
  c.translate(523, 157);
  c.scale(2.3, 2.3);
  drawEnemy(c, 'sipahi', 0, 0, Math.PI, 1, false, false);
  c.restore();

  for (const x of [399, 431, 463]) {
    line(c, x, 157, x + 15, 157, NIGHT, 7);
    line(c, x, 157, x + 15, 157, GOLD, 3);
  }
}

export function drawLesson(c: Ctx, key: Lesson): void {
  c.save();
  c.setLineDash([]);
  box(c, 1, 1, WIDTH - 2, HEIGHT - 2, NIGHT, GOLD, 24);
  c.beginPath();
  c.roundRect(4, 4, WIDTH - 8, HEIGHT - 8, 21);
  c.clip();
  snow(c);

  switch (key) {
    case 'tut.move': movement(c); break;
  }

  c.restore();
}
