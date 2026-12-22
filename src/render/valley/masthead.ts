import { GOLD, PAPER } from '../cover.ts';
import { line, type Ctx } from '../primitives.ts';

export function masthead(c: Ctx, title: string, operation: string): void {
  c.save();
  const shade = c.createLinearGradient(0, 0, 0, 1280);
  shade.addColorStop(0, '#04131fee');
  shade.addColorStop(0.12, '#0916269c');
  shade.addColorStop(0.25, '#0c172200');
  shade.addColorStop(0.50, '#08152100');
  shade.addColorStop(0.71, '#071521e8');
  shade.addColorStop(0.83, '#071521');
  shade.addColorStop(1, '#091a28');
  c.fillStyle = shade;
  c.fillRect(0, 0, 720, 1280);
  c.textAlign = 'center';
  c.textBaseline = 'middle';
  c.fillStyle = '#ffd797';
  c.font = '700 23px system-ui, sans-serif';
  c.letterSpacing = /[\u0900-\u097f]/u.test(operation) ? '0px' : '5px';
  c.fillText(operation.toUpperCase(), 360, 64, 350);
  line(c, 95, 64, 163, 64, GOLD, 2);
  line(c, 557, 64, 625, 64, GOLD, 2);
  c.fillStyle = PAPER;
  c.font = 'bold 122px Georgia, "Noto Serif", serif';
  c.letterSpacing = /[\u0900-\u097f]/u.test(title) ? '0px' : '6px';
  c.shadowColor = '#071521';
  c.shadowOffsetY = 6;
  c.shadowBlur = 18;
  c.fillText(title.toUpperCase(), 363, 165, 632);
  c.restore();

  c.save();
  c.translate(360, 897);
  line(c, -96, 0, -20, 0, '#ebbf7fbe', 2);
  line(c, 20, 0, 96, 0, '#ebbf7fbe', 2);
  c.fillStyle = GOLD;
  c.rotate(Math.PI / 4);
  c.fillRect(-6, -6, 12, 12);
  c.restore();
}
