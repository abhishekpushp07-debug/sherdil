import { disc, PAL, type Ctx } from './primitives.ts';

const poleX = 157;
const poleFoot = 412;
const hoistX = 159;
const hoistY = 101;
const flagWidth = 170;
const flagHeight = flagWidth * 2 / 3;
const bandHeight = flagHeight / 3;
const clothSamples = 24;

function clothPath(c: Ctx, top: number, bottom: number, wave: (x: number) => number): void {
  const step = flagWidth / clothSamples;
  c.beginPath();
  c.moveTo(hoistX, hoistY + top);
  for (let i = 1; i <= clothSamples; i++) {
    const x = i * step;
    c.lineTo(hoistX + x, hoistY + top + wave(x));
  }
  for (let i = clothSamples; i >= 0; i--) {
    const x = i * step;
    c.lineTo(hoistX + x, hoistY + bottom + wave(x));
  }
  c.closePath();
}

function drawPole(c: Ctx): void {
  const snowShadow = c.createRadialGradient(poleX, poleFoot, 0, poleX, poleFoot, 8);
  snowShadow.addColorStop(0, 'rgba(26, 44, 62, .34)');
  snowShadow.addColorStop(1, 'rgba(26, 44, 62, 0)');
  c.fillStyle = snowShadow;
  c.fillRect(poleX - 8, poleFoot - 8, 16, 16);

  const steel = c.createLinearGradient(poleX - 3, 0, poleX + 3, 0);
  steel.addColorStop(0, '#7b8691');
  steel.addColorStop(.34, '#eeeae0');
  steel.addColorStop(.65, '#b7c0c4');
  steel.addColorStop(1, '#586776');
  c.fillStyle = steel;
  c.beginPath();
  c.moveTo(poleX - 2, 89);
  c.lineTo(poleX + 2, 89);
  c.lineTo(poleX + 3, poleFoot - 1);
  c.quadraticCurveTo(poleX, poleFoot + 1, poleX - 3, poleFoot - 1);
  c.closePath();
  c.fill();
  disc(c, poleX, 89, 3, '#aebbc4');
  disc(c, poleX - .8, 88.2, 1.2, '#f0e9d8');
}

function drawChakra(c: Ctx, wave: (x: number) => number): void {
  const centre = flagWidth / 2;
  const radius = bandHeight * .4;
  c.save();
  c.translate(hoistX + centre, hoistY + flagHeight / 2 + wave(centre));
  const slope = (wave(centre + 1) - wave(centre - 1)) / 2;
  c.transform(1, slope, 0, 1, 0, 0);
  c.strokeStyle = PAL.navy;
  c.beginPath();
  c.arc(0, 0, radius, 0, 2 * Math.PI);
  c.lineWidth = 1.35;
  c.stroke();

  c.beginPath();
  for (let i = 0; i < 24; i++) {
    const angle = i * Math.PI / 12;
    c.moveTo(0, 0);
    c.lineTo(radius * Math.cos(angle), radius * Math.sin(angle));
  }
  c.lineWidth = .7;
  c.lineCap = 'butt';
  c.stroke();
  disc(c, 0, 0, 2, PAL.navy);
  c.restore();
}

/** Draws the Tiranga in the story panel's local 640 × 520 coordinates. */
export function drawTiranga(c: Ctx, seconds: number): void {
  const phase = Number.isFinite(seconds) ? seconds * 1.7 : 0;
  const wave = (x: number): number => {
    const fly = x / flagWidth;
    return 4 * fly * Math.sin(phase - 6 * fly) + 1.2 * fly * Math.sin(1.6 * phase - 11 * fly);
  };

  c.save();
  drawPole(c);

  clothPath(c, 0, flagHeight, wave);
  c.fillStyle = PAL.white;
  c.fill();
  clothPath(c, 0, bandHeight, wave);
  c.fillStyle = PAL.saffron;
  c.fill();
  clothPath(c, bandHeight * 2, flagHeight, wave);
  c.fillStyle = PAL.flagGreen;
  c.fill();
  drawChakra(c, wave);

  // Soft highlights and shadows move with the shallow bends in the cloth.
  const folds = c.createLinearGradient(hoistX, 0, hoistX + flagWidth, 0);
  for (let i = 0; i <= 8; i++) {
    const fly = i / 8;
    const light = fly * Math.cos(phase - 6 * fly);
    const tint = light >= 0 ? '255, 247, 225' : '18, 36, 53';
    folds.addColorStop(fly, `rgba(${tint}, ${Math.abs(light) * .13})`);
  }
  clothPath(c, 0, flagHeight, wave);
  c.fillStyle = folds;
  c.fill();
  c.restore();
}
