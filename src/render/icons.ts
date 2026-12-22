// Field equipment drawn in a 100-unit square for cards and compact HUD slots.
import { box, disc, line, PAL, type Ctx } from './primitives.ts';

export const ICON_IDS = ['insas', 'lmg', 'sniper', 'grenade', 'mortar', 'bofors', 'bayonet', 'jacket', 'helmet', 'dawai', 'rifle', 'marksman', 'gunner', 'medic', 'squad', 'heal'] as const;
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

function shape(c: Ctx, corners: ReadonlyArray<readonly [number, number]>, fill = steel, edge = brass, width = 2.2): void {
  c.beginPath();
  for (const [x, y] of corners) c.lineTo(x, y);
  c.closePath(); c.fillStyle = fill; c.fill();
  c.strokeStyle = edge; c.lineWidth = width; c.lineJoin = 'round'; c.stroke();
}

function tilt(c: Ctx, angle: number): void {
  c.translate(50, 50); c.rotate(angle); c.translate(-50, -50);
}

function slotStroke(size: number): number {
  return Math.max(2, size * .032) * 100 / size;
}

function isHudSize(size: number): boolean {
  return size > 0 && size <= 40;
}

function insas(c: Ctx): void {
  tilt(c, -.24);
  shape(c, [[13, 45], [27, 44], [41, 48], [41, 53], [25, 54], [14, 62], [12, 60]], '#755b40');
  shape(c, [[33, 52], [42, 53], [39, 65], [33, 64]], '#755b40');
  shape(c, [[46, 53], [54, 52], [55, 61], [61, 69], [55, 74], [48, 68], [44, 56]], '#826648');
  shape(c, [[34, 44], [63, 44], [70, 47], [70, 51], [58, 55], [34, 54]]);
  box(c, 56, 44, 14, 8, '#836546', brass, 1);
  line(c, 69, 47, 88, 47, light, 3.2);
  line(c, 79, 47, 77, 41, brass, 2);
  line(c, 36, 44, 36, 41, brass, 2);
  line(c, 41, 48, 46, 48, light, 1.8);
  line(c, 58, 48, 65, 48, light, 1.6);
}

function insasSlot(c: Ctx, size: number): void {
  tilt(c, -.24);
  const stroke = slotStroke(size);
  shape(c, [[13, 45], [27, 44], [35, 45], [63, 44], [70, 47], [70, 51], [56, 55],
    [55, 60], [61, 69], [55, 74], [48, 68], [46, 55], [41, 55], [39, 65], [33, 64],
    [33, 55], [25, 55], [14, 62]], '#755b40', brass, stroke);
  line(c, 70, 47, 87, 47, light, stroke);
  line(c, 78, 47, 77, 41, brass, stroke);
}

function lmg(c: Ctx): void {
  tilt(c, -.08);
  shape(c, [[12, 46], [35, 43], [38, 53], [24, 57], [12, 63], [13, 53]], '#695440');
  shape(c, [[31, 54], [39, 55], [36, 67], [31, 67]], '#695440');
  shape(c, [[42, 54], [60, 54], [61, 58], [60, 72], [42, 73], [39, 68]], '#756743');
  box(c, 32, 43, 36, 13, steel, brass, 2);
  line(c, 67, 47, 89, 47, light, 4.7);
  line(c, 84, 47, 89, 47, brass, 6);
  line(c, 72, 49, 66, 68, brass, 2.8);
  line(c, 72, 49, 82, 68, brass, 2.8);
  line(c, 66, 68, 63, 68, light, 2);
  line(c, 82, 68, 86, 68, light, 2);
  line(c, 39, 47, 56, 47, light, 1.8);
  line(c, 45, 62, 54, 62, light, 1.8);
}

function lmgSlot(c: Ctx, size: number): void {
  tilt(c, -.08);
  const stroke = slotStroke(size);
  shape(c, [[12, 46], [35, 43], [68, 43], [68, 55], [61, 56], [60, 72], [42, 73],
    [39, 68], [40, 56], [37, 56], [35, 66], [31, 66], [31, 55], [24, 57], [12, 63]], '#756743', brass, stroke);
  line(c, 68, 47, 88, 47, light, Math.max(stroke, 6));
  line(c, 72, 49, 66, 68, brass, stroke);
  line(c, 72, 49, 82, 68, brass, stroke);
}

function sniper(c: Ctx): void {
  tilt(c, -.28);
  shape(c, [[11, 48], [23, 43], [37, 44], [41, 49], [66, 49], [64, 55], [42, 58],
    [37, 66], [31, 66], [31, 59], [22, 61], [12, 66]], '#666347');
  shape(c, [[36, 46], [64, 46], [69, 51], [63, 54], [36, 54]]);
  line(c, 65, 49, 90, 49, light, 3);
  line(c, 88, 49, 92, 49, brass, 5.2);
  line(c, 41, 40, 41, 46, brass, 2);
  line(c, 55, 40, 55, 46, brass, 2);
  shape(c, [[33, 35], [51, 35], [58, 31], [65, 31], [65, 41], [59, 41], [53, 39], [33, 39]], navy);
  line(c, 47, 35, 47, 32, light, 2.6);
  line(c, 17, 54, 27, 50, light, 1.8);
  line(c, 45, 50, 56, 50, light, 1.8);
}

function sniperSlot(c: Ctx, size: number): void {
  tilt(c, -.28);
  const stroke = slotStroke(size);
  shape(c, [[12, 49], [23, 43], [36, 44], [42, 47], [67, 47], [65, 54], [42, 58],
    [37, 66], [31, 66], [31, 59], [22, 61], [13, 66]], '#666347', brass, stroke);
  line(c, 66, 49, 89, 49, light, stroke);
  line(c, 41, 36, 41, 46, brass, stroke);
  line(c, 55, 36, 55, 46, brass, stroke);
  line(c, 33, 35, 64, 35, light, stroke);
  line(c, 59, 35, 64, 35, brass, Math.max(stroke, 7));
}

function grenadeBody(c: Ctx, width: number): void {
  c.beginPath(); c.moveTo(39, 40); c.bezierCurveTo(29, 49, 27, 68, 36, 78);
  c.bezierCurveTo(43, 88, 57, 88, 65, 78); c.bezierCurveTo(74, 67, 72, 49, 63, 40);
  c.quadraticCurveTo(50, 34, 39, 40); c.closePath();
  c.fillStyle = '#56604b'; c.fill(); c.strokeStyle = brass; c.lineWidth = width; c.stroke();
}

function grenade(c: Ctx): void {
  c.translate(0, -5);
  tilt(c, .22);
  disc(c, 66, 28, 5.5, navy, light, 2);
  box(c, 42, 26, 19, 13, steel, brass, 3);
  line(c, 50, 27, 60, 27, light, 2);
  grenadeBody(c, 2.5);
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

function grenadeSlot(c: Ctx, size: number): void {
  c.translate(0, -5);
  tilt(c, .22);
  const stroke = slotStroke(size);
  disc(c, 66, 28, 6, navy, light, stroke);
  shape(c, [[42, 26], [61, 26], [61, 39], [42, 39]], steel, brass, stroke);
  grenadeBody(c, stroke);
  c.beginPath(); c.moveTo(37, 60); c.quadraticCurveTo(51, 67, 66, 60);
  c.strokeStyle = brass; c.lineWidth = stroke; c.stroke();
}

const mortarBase = [[26, 76], [43, 68], [65, 69], [75, 79], [71, 84], [27, 84]] as const;

function mortar(c: Ctx): void {
  shape(c, mortarBase, '#6e6046');
  line(c, 55, 49, 53, 72, brass, 3.8);
  line(c, 55, 49, 74, 74, brass, 3.8);
  line(c, 56, 58, 70, 65, shadow, 3);
  shape(c, [[39, 75], [33, 70], [59, 26], [67, 31], [43, 75]]);
  line(c, 39, 68, 63, 30, light, 1.9);
  shape(c, [[57, 25], [61, 18], [73, 25], [68, 33]], '#52616a');
  line(c, 62, 22, 69, 26, navy, 2.5);
  disc(c, 55, 49, 4.4, navy, brass, 2);
  line(c, 31, 80, 68, 80, light, 1.8);
}

function mortarSlot(c: Ctx, size: number): void {
  const stroke = slotStroke(size);
  shape(c, mortarBase, '#6e6046', brass, stroke);
  line(c, 55, 49, 73, 74, brass, stroke);
  shape(c, [[33, 70], [57, 26], [61, 18], [73, 25], [67, 32], [43, 75], [39, 75]], steel, brass, stroke);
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
  line(c, 35, 62, 47, 74, brass, 1.8);
  line(c, 35, 74, 47, 62, brass, 1.8);
  disc(c, 41, 68, 3, light);
}

function boforsSlot(c: Ctx, size: number): void {
  const stroke = slotStroke(size);
  shape(c, [[12, 78], [34, 61], [38, 47], [47, 38], [55, 43], [88, 21], [91, 27], [60, 49],
    [61, 57], [72, 67], [70, 71], [53, 64], [43, 66], [19, 80]], '#6b654c', brass, stroke);
  disc(c, 41, 68, 11.5, navy, brass, stroke);
  disc(c, 41, 68, 3, light);
}

function bayonet(c: Ctx): void {
  tilt(c, .68);
  shape(c, [[45, 60], [45, 29], [51, 14], [55, 27], [56, 51], [53, 60]], '#76838a');
  shape(c, [[52, 20], [55, 27], [56, 51], [53, 58], [51, 57]], light, light, 1.2);
  line(c, 48, 33, 48, 54, '#243c4a', 2.4);
  shape(c, [[45, 62], [54, 62], [55, 81], [52, 86], [45, 86], [42, 81]], '#735844');
  line(c, 38, 62, 60, 62, light, 4);
  line(c, 46, 68, 52, 68, brass, 1.9);
  line(c, 46, 73, 52, 73, brass, 1.9);
  line(c, 46, 78, 52, 78, brass, 1.9);
}

function bayonetSlot(c: Ctx, size: number): void {
  tilt(c, .68);
  const stroke = slotStroke(size);
  shape(c, [[45, 60], [45, 29], [51, 15], [55, 28], [55, 51], [53, 60]], '#76838a', light, stroke);
  shape(c, [[45, 62], [54, 62], [54, 81], [51, 85], [46, 85], [43, 81]], '#735844', brass, stroke);
  line(c, 39, 62, 59, 62, light, stroke);
}

function jacket(c: Ctx, size: number): void {
  const small = isHudSize(size);
  const stroke = small ? slotStroke(size) : 2.2;
  shape(c, [[27, 23], [39, 19], [44, 28], [56, 28], [61, 19], [73, 23], [77, 43],
    [71, 50], [75, 78], [67, 83], [33, 83], [25, 78], [29, 50], [23, 43]], '#59634b', brass, stroke);
  if (small) {
    line(c, 34, 32, 39, 44, light, stroke);
    line(c, 66, 32, 61, 44, light, stroke);
    shape(c, [[37, 55], [63, 55], [63, 71], [37, 71]], '#727054', brass, stroke);
    return;
  }
  shape(c, [[30, 51], [40, 43], [60, 43], [70, 51], [66, 74], [34, 74]], '#3c4b42');
  line(c, 30, 30, 35, 43, light, 2.4);
  line(c, 70, 30, 65, 43, light, 2.4);
  for (const x of [36, 46, 56]) {
    box(c, x, 55, 8, 15, '#727054', brass, 1);
    line(c, x + 1, 60, x + 7, 60, light, 1.5);
  }
  line(c, 33, 77, 67, 77, brass, 1.8);
}

function helmet(c: Ctx, size: number): void {
  const small = isHudSize(size);
  const stroke = small ? slotStroke(size) : 2.5;
  c.beginPath(); c.moveTo(18, 61); c.bezierCurveTo(17, 32, 31, 22, 51, 22);
  c.bezierCurveTo(73, 22, 83, 36, 84, 54); c.lineTo(76, 59); c.lineTo(61, 59);
  c.lineTo(56, 69); c.lineTo(29, 69); c.closePath();
  c.fillStyle = '#576453'; c.fill(); c.strokeStyle = brass; c.lineWidth = small ? stroke : 2.6; c.stroke();
  c.beginPath(); c.moveTo(24, 51); c.bezierCurveTo(45, 40, 65, 42, 78, 49);
  if (!small) { c.moveTo(43, 26); c.quadraticCurveTo(36, 35, 35, 45); }
  c.strokeStyle = light; c.lineWidth = small ? stroke : 2; c.stroke();
  if (!small) line(c, 28, 56, 74, 53, shadow, 3.5);
  line(c, 42, 64, 49, 78, brass, stroke);
  line(c, 49, 78, 57, 78, brass, stroke);
  line(c, 57, 78, 67, 59, brass, stroke);
  if (!small) disc(c, 41, 61, 2.3, light);
}

function dawai(c: Ctx, size: number): void {
  const stroke = isHudSize(size) ? slotStroke(size) : 3;
  c.beginPath(); c.roundRect(37, 24, 26, 20, 5);
  c.strokeStyle = brass; c.lineWidth = stroke; c.stroke();
  c.beginPath(); c.roundRect(23, 39, 54, 39, 7);
  c.fillStyle = PAL.white; c.fill();
  c.strokeStyle = brass; c.lineWidth = stroke; c.stroke();
  line(c, 41, 58, 59, 58, PAL.green, 6);
  line(c, 50, 49, 50, 67, PAL.green, 6);
}

function saathi(c: Ctx, band: string): void {
  shape(c, [[20, 79], [22, 67], [31, 59], [41, 56], [42, 49], [59, 49], [59, 56],
    [69, 59], [78, 67], [80, 79], [75, 83], [25, 83]], '#535f4a');
  shape(c, [[37, 35], [61, 35], [64, 45], [60, 52], [61, 57], [54, 63], [46, 59],
    [40, 54], [37, 44]], '#ac7e54');
  c.beginPath(); c.moveTo(33, 43); c.lineTo(33, 36); c.bezierCurveTo(34, 22, 43, 19, 53, 20);
  c.quadraticCurveTo(65, 20, 69, 37); c.lineTo(73, 41); c.lineTo(59, 43); c.closePath();
  c.fillStyle = '#5a6457'; c.fill(); c.strokeStyle = brass; c.lineWidth = 2.4; c.stroke();
  c.beginPath(); c.moveTo(37, 35); c.quadraticCurveTo(50, 31, 64, 35);
  c.strokeStyle = light; c.lineWidth = 1.8; c.stroke();
  line(c, 60, 46, 61, 46, navy, 2.2);
  line(c, 54, 55, 58, 55, navy, 1.6);
  line(c, 37, 60, 45, 72, light, 2.2);
  line(c, 64, 60, 58, 72, light, 2.2);
  shape(c, [[23, 69], [28, 64], [36, 74], [30, 80]], band, '#b4a07b');
  line(c, 46, 77, 68, 77, shadow, 1.8);
}

function squad(c: Ctx): void {
  shape(c, [[28, 65], [50, 33], [72, 65]], '#1f3742', shadow);
  for (const [x, y] of [[28, 65], [72, 65], [50, 33]] as const) {
    disc(c, x, y, 11, navy, brass, 2.4);
    disc(c, x, y, 6.5, light);
  }
}

function heal(c: Ctx): void {
  tilt(c, -.13);
  shape(c, [[29, 36], [31, 26], [45, 26], [47, 36], [55, 42], [59, 62], [54, 76],
    [45, 81], [27, 78], [18, 68], [18, 50], [21, 42]], '#4f655a');
  box(c, 28, 20, 19, 10, steel, brass, 2);
  line(c, 22, 66, 28, 73, light, 2);
  c.beginPath(); c.moveTo(38, 44); c.quadraticCurveTo(51, 58, 43, 63);
  c.quadraticCurveTo(38, 68, 32, 63); c.quadraticCurveTo(24, 58, 38, 44);
  c.closePath(); c.fillStyle = '#b9d7d2'; c.fill();
  shape(c, [[55, 56], [70, 51], [84, 55], [88, 65], [82, 77], [64, 82], [53, 76]], '#b99063');
  line(c, 57, 72, 75, 66, light, 2.3);
  line(c, 61, 77, 78, 71, light, 2.3);
  disc(c, 77, 63, 10, '#e6c999', light, 2);
  disc(c, 77, 63, 6.3, '#b99063', shadow, 1.5);
  disc(c, 77, 63, 2.6, navy);
}

const art: Record<IconId, (c: Ctx, size: number) => void> = {
  insas, lmg, sniper, grenade, mortar, bofors, bayonet, jacket, helmet, dawai,
  rifle: c => saathi(c, '#ffffff'), marksman: c => saathi(c, '#f1c40f'),
  gunner: c => saathi(c, '#e67e22'), medic: c => saathi(c, '#e74c3c'),
  squad, heal,
};

const slotArt: Partial<Record<IconId, (c: Ctx, size: number) => void>> = {
  insas: insasSlot, lmg: lmgSlot, sniper: sniperSlot, grenade: grenadeSlot, mortar: mortarSlot, bofors: boforsSlot,
  bayonet: bayonetSlot,
};

/** Draw one icon with its top-left corner at (x, y). All measurements are relative to `size`. */
export function drawIcon(c: Ctx, id: IconId, x: number, y: number, size: number): void {
  c.save(); c.translate(x, y); c.scale(size / 100, size / 100);
  plate(c);
  const slot = isHudSize(size) ? slotArt[id] : undefined;
  if (slot) slot(c, size);
  else art[id](c, size);
  c.restore();
}
