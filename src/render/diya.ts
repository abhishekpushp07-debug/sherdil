import type { Ctx } from './primitives.ts';

function bowl(c: Ctx): void {
  c.save();
  c.translate(39, 108);
  c.scale(1, 0.23);
  const shadow = c.createRadialGradient(0, 0, 5, 0, 0, 32);
  shadow.addColorStop(0, '#100d0ac9');
  shadow.addColorStop(1, '#100d0a00');
  c.beginPath();
  c.ellipse(0, 0, 32, 32, 0, 0, Math.PI * 2);
  c.fillStyle = shadow;
  c.fill();
  c.restore();

  const clay = c.createLinearGradient(23, 78, 45, 110);
  clay.addColorStop(0, '#df9565');
  clay.addColorStop(0.38, '#b46742');
  clay.addColorStop(0.78, '#80412a');
  clay.addColorStop(1, '#47261d');
  c.beginPath();
  c.moveTo(7, 83);
  c.bezierCurveTo(9, 97, 20, 107, 36, 110);
  c.bezierCurveTo(54, 112, 69, 99, 75, 82);
  c.bezierCurveTo(63, 88, 23, 89, 7, 83);
  c.closePath();
  c.fillStyle = clay;
  c.fill();

  c.beginPath();
  c.moveTo(7, 83);
  c.bezierCurveTo(14, 74, 36, 73, 53, 77);
  c.quadraticCurveTo(67, 81, 75, 82);
  c.bezierCurveTo(68, 91, 55, 95, 36, 95);
  c.bezierCurveTo(21, 95, 9, 91, 7, 83);
  c.closePath();
  c.fillStyle = '#d18d5c';
  c.fill();

  const oil = c.createLinearGradient(42, 77, 42, 92);
  oil.addColorStop(0, '#503323');
  oil.addColorStop(0.64, '#7c4b2b');
  oil.addColorStop(1, '#9c6235');
  c.beginPath();
  c.moveTo(11, 84);
  c.bezierCurveTo(22, 76, 44, 77, 56, 80);
  c.quadraticCurveTo(65, 82, 70, 83);
  c.bezierCurveTo(60, 90, 50, 92, 36, 92);
  c.bezierCurveTo(23, 92, 13, 89, 11, 84);
  c.closePath();
  c.fillStyle = oil;
  c.fill();

  c.lineCap = 'round';
  c.lineWidth = 1.2;
  c.strokeStyle = '#ffd19a92';
  c.beginPath();
  c.moveTo(13, 88);
  c.bezierCurveTo(22, 94, 44, 96, 58, 92);
  c.stroke();
  c.lineWidth = 0.55;
  c.strokeStyle = '#69381f65';
  c.beginPath();
  c.moveTo(17, 97);
  c.bezierCurveTo(27, 104, 49, 105, 62, 95);
  c.stroke();
}

function flame(c: Ctx, seconds: number): void {
  const sway = 2.5 * Math.sin(seconds * 2.1) + 0.9 * Math.sin(seconds * 3.7 + 0.4);
  const tip = 23 + 2.7 * Math.sin(seconds * 2.8 + 0.6);
  const amber = c.createLinearGradient(54, tip, 54, 81);
  amber.addColorStop(0, '#eb8748');
  amber.addColorStop(0.55, '#ffbd69');
  amber.addColorStop(0.82, '#f39b49');
  amber.addColorStop(1, '#c76536');
  c.beginPath();
  c.moveTo(55, 81);
  c.bezierCurveTo(46, 81, 42, 71, 47, 61);
  c.bezierCurveTo(52, 51, 60 + sway, 42, 56 + sway, 33);
  c.quadraticCurveTo(55 + sway, 28, 52 + sway, tip);
  c.bezierCurveTo(63 + sway, 29, 67 + sway, 45, 64, 59);
  c.bezierCurveTo(62, 68, 65, 78, 55, 81);
  c.closePath();
  c.fillStyle = amber;
  c.fill();

  const gold = c.createLinearGradient(56, tip + 15, 56, 80);
  gold.addColorStop(0, '#ffd28c');
  gold.addColorStop(0.62, '#fff3bd');
  gold.addColorStop(1, '#ffc477');
  c.beginPath();
  c.moveTo(55, 80);
  c.bezierCurveTo(48, 79, 47, 71, 51, 64);
  c.bezierCurveTo(55, 56, 59 + sway * 0.6, 49, 57 + sway * 0.7, tip + 15);
  c.bezierCurveTo(63 + sway * 0.6, 49, 58, 58, 61, 66);
  c.bezierCurveTo(64, 73, 60, 79, 55, 80);
  c.closePath();
  c.fillStyle = gold;
  c.fill();
}

/** Draw a clay diya centered in its box. Time is in seconds. */
export function drawDiya(c: Ctx, x: number, y: number, w: number, h: number, seconds: number): void {
  const scale = Math.min(w / 80, h / 120);
  if (!Number.isFinite(scale) || scale <= 0) return;
  c.save();
  c.translate(x + (w - 80 * scale) / 2, y + (h - 120 * scale) / 2);
  c.scale(scale, scale);

  const glow = c.createRadialGradient(47, 59, 2, 47, 59, 32);
  glow.addColorStop(0, '#ffb35f3b');
  glow.addColorStop(0.54, '#ffc46716');
  glow.addColorStop(1, '#ffc46700');
  c.beginPath();
  c.ellipse(47, 59, 32, 32, 0, 0, Math.PI * 2);
  c.fillStyle = glow;
  c.fill();

  bowl(c);
  flame(c, Number.isFinite(seconds) ? seconds : 0);
  c.beginPath();
  c.moveTo(44, 88);
  c.bezierCurveTo(49, 88, 54, 85, 55, 79);
  c.lineWidth = 2.7;
  c.strokeStyle = '#d4b99b';
  c.stroke();
  c.beginPath();
  c.moveTo(54, 82);
  c.quadraticCurveTo(56, 79, 55, 76);
  c.lineWidth = 2.15;
  c.strokeStyle = '#573523';
  c.stroke();
  c.restore();
}
