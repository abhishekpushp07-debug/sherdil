import { PAL, type Ctx } from './primitives.ts';

type Area = { x: number; y: number; w: number; h: number };

function star(c: Ctx, x: number, y: number, r: number, filled: boolean): void {
  const points = Array.from({ length: 10 }, (_, i) => {
    const radius = i % 2 ? r * .46 : r;
    const angle = i * Math.PI / 5 - Math.PI / 2;
    return { x: x + Math.cos(angle) * radius, y: y + Math.sin(angle) * radius };
  });
  c.beginPath();
  for (const point of points) c.lineTo(point.x, point.y);
  c.closePath();
  if (filled) {
    const gold = c.createLinearGradient(x - r * .55, y - r, x + r * .45, y + r);
    gold.addColorStop(0, '#fff4bd');
    gold.addColorStop(.38, '#ffd77a');
    gold.addColorStop(.72, PAL.josh);
    gold.addColorStop(1, '#a76727');
    c.fillStyle = gold; c.fill();
  }
  c.lineWidth = Math.max(1.2, r * .049);
  c.strokeStyle = filled ? '#ffe5a7' : '#a89773';
  c.lineJoin = 'round'; c.stroke();

  if (!filled) return;
  // Alternating faces meet at the raised centre, suggesting a stamped star.
  for (let i = 0; i < points.length; i++) {
    const a = points[i]!, b = points[(i + 1) % points.length]!;
    c.beginPath(); c.moveTo(x, y); c.lineTo(a.x, a.y); c.lineTo(b.x, b.y); c.closePath();
    c.fillStyle = i % 2 ? '#fff8cf35' : '#64350e35'; c.fill();
  }
}

export function drawStars(c: Ctx, { x, y, w, h }: Area, filled: number): void {
  const column = w / 3;
  const radius = Math.min(column * .39, h * .42);
  c.save();
  for (let i = 0; i < 3; i++) star(c, x + (i + .5) * column, y + h * .52, radius, i < filled);
  c.restore();
}
