// Field equipment drawn in a 100-unit square for cards and compact HUD slots.
import { PAL, box, disc, line, text, type Ctx } from './primitives.ts';

export const ICON_IDS = ['insas', 'lmg', 'sniper', 'grenade', 'mortar', 'bofors', 'bayonet', 'jacket', 'helmet', 'dawai', 'rifle', 'marksman', 'gunner', 'medic'] as const;
export type IconId = (typeof ICON_IDS)[number];

const navy = '#132733';
const steel = '#374753';
const brass = '#e5bd77';
const light = '#fae7bc';
const shadow = '#836944';

function plate(c: Ctx): void {
  const glaze = c.createLinearGradient(0, 0, 100, 100);
  glaze.addColorStop(0, '#2b4550');
  glaze.addColorStop(.47, navy);
  glaze.addColorStop(1, '#0b1b27');
  c.beginPath(); c.roundRect(1, 1, 98, 98, 13);
  c.fillStyle = glaze; c.fill();
  c.strokeStyle = '#ad8f59'; c.lineWidth = 1.5; c.stroke();
  c.beginPath(); c.roundRect(5, 5, 90, 90, 10);
  c.strokeStyle = '#e5bd7738'; c.lineWidth = 1; c.stroke();
}

function shape(c: Ctx, corners: ReadonlyArray<readonly [number, number]>, fill = steel, edge = brass): void {
  c.beginPath();
  for (const [x, y] of corners) c.lineTo(x, y);
  c.closePath(); c.fillStyle = fill; c.fill();
  c.strokeStyle = edge; c.lineWidth = 2.2; c.lineJoin = 'round'; c.stroke();
}

function tilt(c: Ctx, angle: number): void {
  c.translate(50, 50); c.rotate(angle); c.translate(-50, -50);
}

function insas(c: Ctx): void {
  tilt(c, -.24);
  shape(c, [[13, 46], [30, 44], [43, 48], [42, 53], [25, 56], [14, 62]], '#755b40');
  shape(c, [[33, 52], [42, 53], [39, 65], [33, 64]], '#755b40');
  shape(c, [[47, 53], [55, 52], [54, 62], [59, 70], [53, 74], [47, 67], [44, 56]], '#826648');
  shape(c, [[34, 44], [63, 44], [70, 47], [70, 51], [58, 55], [34, 54]]);
  box(c, 56, 45, 12, 7, '#836546', brass, 1);
  line(c, 69, 47, 88, 47, light, 3.2);
  line(c, 74, 47, 74, 42, brass, 2);
  line(c, 36, 44, 36, 41, brass, 2);
  line(c, 41, 48, 46, 48, light, 1.8);
  line(c, 58, 48, 65, 48, light, 1.6);
}

function lmg(c: Ctx): void {
  tilt(c, -.08);
  shape(c, [[12, 46], [35, 43], [38, 53], [24, 57], [12, 63], [13, 53]], '#695440');
  shape(c, [[31, 54], [39, 55], [36, 67], [31, 67]], '#695440');
  shape(c, [[42, 54], [61, 54], [59, 72], [42, 72], [39, 68]], '#756743');
  box(c, 32, 43, 36, 13, steel, brass, 2);
  line(c, 67, 47, 89, 47, light, 4.7);
  line(c, 84, 47, 89, 47, brass, 6);
  line(c, 71, 50, 66, 67, brass, 2.6);
  line(c, 72, 51, 79, 67, brass, 2.6);
  line(c, 66, 67, 62, 67, light, 2);
  line(c, 79, 67, 83, 67, light, 2);
  line(c, 39, 47, 56, 47, light, 1.8);
  line(c, 45, 62, 54, 62, light, 1.8);
}

function sniper(c: Ctx): void {
  tilt(c, -.28);
  shape(c, [[11, 48], [23, 43], [37, 44], [41, 49], [66, 49], [64, 55], [42, 58],
    [37, 66], [31, 66], [31, 59], [22, 61], [12, 66]], '#666347');
  shape(c, [[36, 46], [64, 46], [69, 51], [63, 54], [36, 54]]);
  line(c, 65, 49, 89, 49, light, 3);
  line(c, 87, 49, 91, 49, brass, 5.2);
  line(c, 42, 42, 42, 46, brass, 2);
  line(c, 54, 42, 54, 46, brass, 2);
  shape(c, [[33, 36], [53, 36], [59, 33], [64, 33], [64, 42], [59, 42], [53, 40], [33, 40]], navy);
  line(c, 47, 36, 47, 33, light, 2.6);
  line(c, 17, 54, 27, 50, light, 1.8);
  line(c, 45, 50, 56, 50, light, 1.8);
}

function grenade(c: Ctx): void {
  tilt(c, .22);
  disc(c, 66, 28, 5.5, navy, light, 2);
  box(c, 42, 26, 19, 13, steel, brass, 3);
  line(c, 50, 27, 60, 27, light, 2);
  c.beginPath(); c.moveTo(39, 40); c.bezierCurveTo(29, 49, 27, 68, 36, 78);
  c.bezierCurveTo(43, 88, 57, 88, 65, 78); c.bezierCurveTo(74, 67, 72, 49, 63, 40);
  c.quadraticCurveTo(50, 34, 39, 40); c.closePath();
  c.fillStyle = '#56604b'; c.fill(); c.strokeStyle = brass; c.lineWidth = 2.5; c.stroke();
  c.beginPath(); c.moveTo(63, 30); c.lineTo(68, 40); c.lineTo(72, 55);
  c.strokeStyle = light; c.lineWidth = 3; c.stroke();
  for (const x of [43, 57]) {
    c.beginPath(); c.moveTo(x, 42); c.quadraticCurveTo(50 + (x - 50) * 1.9, 63, x, 81);
    c.strokeStyle = brass; c.lineWidth = 1.7; c.stroke();
  }
  for (const y of [50, 64, 76]) {
    c.beginPath(); c.moveTo(34, y); c.quadraticCurveTo(50, y + 6, 67, y);
    c.strokeStyle = brass; c.lineWidth = 1.7; c.stroke();
  }
}

function mortar(c: Ctx): void {
  shape(c, [[26, 76], [43, 68], [65, 69], [75, 79], [71, 84], [27, 84]], '#6e6046');
  line(c, 60, 53, 55, 72, brass, 3.8);
  line(c, 60, 53, 74, 74, brass, 3.8);
  line(c, 56, 58, 70, 65, shadow, 3);
  shape(c, [[39, 75], [33, 70], [59, 26], [67, 31], [43, 75]]);
  line(c, 39, 68, 63, 30, light, 1.9);
  shape(c, [[57, 25], [61, 18], [73, 25], [68, 33]], '#52616a');
  line(c, 62, 22, 69, 26, navy, 2.5);
  disc(c, 55, 49, 4.4, navy, brass, 2);
  line(c, 31, 80, 68, 80, light, 1.8);
}

function bofors(c: Ctx): void {
  shape(c, [[40, 58], [41, 66], [18, 81], [10, 82], [13, 77]], '#625640');
  shape(c, [[52, 54], [60, 56], [73, 68], [71, 72], [52, 65]], '#625640');
  shape(c, [[38, 52], [57, 40], [89, 19], [93, 26], [60, 48], [43, 61]]);
  line(c, 58, 43, 87, 24, light, 1.9);
  shape(c, [[38, 46], [47, 38], [57, 46], [61, 61], [41, 65]], '#6b654c');
  line(c, 48, 44, 55, 52, light, 1.8);
  disc(c, 41, 68, 13, navy, brass, 2.5);
  disc(c, 41, 68, 8.5, steel, shadow, 1.8);
  line(c, 41, 60, 41, 76, brass, 1.8);
  line(c, 33, 68, 49, 68, brass, 1.8);
  disc(c, 41, 68, 3, light);
}

function bayonet(c: Ctx): void {
  tilt(c, .68);
  shape(c, [[45, 60], [45, 29], [51, 14], [55, 27], [56, 51], [53, 60]], '#76838a');
  shape(c, [[52, 20], [55, 27], [56, 51], [53, 58], [51, 57]], light);
  line(c, 48, 33, 48, 54, '#243c4a', 2.4);
  shape(c, [[45, 62], [54, 62], [55, 81], [52, 86], [45, 86], [42, 81]], '#735844');
  line(c, 38, 62, 60, 62, light, 4);
  line(c, 46, 68, 52, 68, brass, 1.9);
  line(c, 46, 73, 52, 73, brass, 1.9);
  line(c, 46, 78, 52, 78, brass, 1.9);
}

const art: Partial<Record<IconId, (c: Ctx) => void>> = { insas, lmg, sniper, grenade, mortar, bofors, bayonet };

/** Draw one icon with its top-left corner at (x, y). All measurements are relative to `size`. */
export function drawIcon(c: Ctx, id: IconId, x: number, y: number, size: number): void {
  const draw = art[id];
  if (!draw) {
    box(c, x, y, size, size, '#f4f1e8', PAL.ink, size * 0.16);
    disc(c, x + size / 2, y + size / 2, size * 0.32, PAL.olive, PAL.oliveDark, Math.max(2, size * 0.04));
    text(c, id.slice(0, 2).toUpperCase(), x + size / 2, y + size / 2, size * 0.3, PAL.white, 'center', true);
    return;
  }
  c.save(); c.translate(x, y); c.scale(size / 100, size / 100);
  plate(c);
  draw(c);
  c.restore();
}
