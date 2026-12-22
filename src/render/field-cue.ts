import { GOLD, NIGHT, PAPER } from './cover.ts';
import type { HudArrow } from './hud-edge.ts';
import { drawPickupIcon, type Supply } from './pickup-icon.ts';
import { box, disc, line, type Ctx } from './primitives.ts';

type CueKind = 'delivery' | 'rescue' | 'return' | 'hold' | 'summit' | 'target' | 'crate' | 'medical';

function pictogram(c: Ctx, kind: CueKind): void {
  c.fillStyle = PAPER;
  switch (kind) {
    case 'delivery':
    case 'crate':
      box(c, -12, -9, 24, 18, PAPER, undefined, 2);
      line(c, -10, -3, 10, -3, NIGHT, 2.5);
      line(c, 0, -7, 0, 2, NIGHT, 2.5);
      break;
    case 'rescue':
    case 'medical':
      box(c, -4, -12, 8, 24, PAPER, undefined, 2);
      box(c, -12, -4, 24, 8, PAPER, undefined, 2);
      break;
    case 'return':
      box(c, -9, -2, 18, 13, PAPER, undefined, 2);
      c.beginPath();
      c.moveTo(-14, 0);
      c.lineTo(0, -13);
      c.lineTo(14, 0);
      c.closePath();
      c.fill();
      box(c, -3, 3, 6, 8, NIGHT, undefined, 1);
      break;
    case 'hold':
      c.beginPath();
      c.moveTo(0, -12);
      c.lineTo(11, -8);
      c.lineTo(11, 0);
      c.quadraticCurveTo(10, 8, 0, 13);
      c.quadraticCurveTo(-10, 8, -11, 0);
      c.lineTo(-11, -8);
      c.closePath();
      c.fill();
      line(c, 0, -6, 0, 7, NIGHT, 2.5);
      break;
    case 'summit':
      c.beginPath();
      c.moveTo(-14, 10);
      c.lineTo(-6, -6);
      c.lineTo(-1, 2);
      c.lineTo(6, -11);
      c.lineTo(14, 10);
      c.closePath();
      c.fill();
      break;
    case 'target':
      disc(c, 0, 0, 10, NIGHT, PAPER, 3.5);
      disc(c, 0, 0, 3.5, PAPER);
      break;
  }
}

/** Draw at logical canvas coordinates, with zero radians pointing right. */
export function drawFieldCue(c: Ctx, cue: { x: number; y: number; angle: number }, kind: CueKind, accent = GOLD, pickup?: Supply): void {
  c.save();
  c.translate(cue.x, cue.y);
  disc(c, 0, 0, 23, NIGHT);
  disc(c, 0, 0, 20, NIGHT, accent, 2.5);

  c.save();
  c.rotate(cue.angle);
  c.beginPath();
  c.moveTo(18, -10);
  c.lineTo(35, 0);
  c.lineTo(18, 10);
  c.closePath();
  c.lineJoin = 'round';
  c.strokeStyle = NIGHT;
  c.lineWidth = 4;
  c.stroke();
  c.fillStyle = accent;
  c.fill();
  c.restore();

  if (pickup) drawPickupIcon(c, pickup, 0, 0);
  else pictogram(c, kind);
  c.restore();
}

export function drawHudArrow(c: Ctx, arrow: HudArrow): void {
  if (arrow.kind === 'goal') drawFieldCue(c, arrow, arrow.symbol, '#a3dfb6');
  else drawFieldCue(c, arrow, arrow.kind, arrow.kind === 'medical' ? PAPER : GOLD, arrow.pickup);
}
