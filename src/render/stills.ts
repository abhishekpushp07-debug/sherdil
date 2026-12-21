// The eleven story pictures. Like everything else they are drawn from shapes; each fits a 640 x 520 box.
import { PAL, box, disc, drawPickup, drawSoldier, line, type Ctx } from './draw.ts';

export const STILL_KEYS = ['story.1', 'story.2', 'story.3', 'story.4', 'story.5', 'story.6', 'story.p2.1', 'story.p2.2', 'story.p2.3', 'story.end1', 'story.end2'] as const;
export type StillKey = (typeof STILL_KEYS)[number];
const W = 640, H = 520;

function sky(c: Ctx, top: string, bottom: string): void {
  const g = c.createLinearGradient(0, 0, 0, H);
  g.addColorStop(0, top); g.addColorStop(1, bottom);
  c.fillStyle = g; c.fillRect(0, 0, W, H);
}
function peak(c: Ctx, x: number, base: number, w: number, h: number, fill: string, snow: string | null): void {
  c.beginPath(); c.moveTo(x - w / 2, base); c.lineTo(x, base - h); c.lineTo(x + w / 2, base); c.closePath(); c.fillStyle = fill; c.fill();
  if (snow) { c.beginPath(); c.moveTo(x - w * 0.14, base - h * 0.72); c.lineTo(x, base - h); c.lineTo(x + w * 0.14, base - h * 0.72); c.lineTo(x + w * 0.05, base - h * 0.64); c.lineTo(x - w * 0.04, base - h * 0.7); c.closePath(); c.fillStyle = snow; c.fill(); }
}
function pine(c: Ctx, x: number, y: number, s: number): void {
  box(c, x - 3 * s, y - 8 * s, 6 * s, 10 * s, '#5b4027');
  for (let i = 0; i < 3; i++) { c.beginPath(); c.moveTo(x - (16 - i * 3) * s, y - (8 + i * 12) * s); c.lineTo(x, y - (30 + i * 12) * s); c.lineTo(x + (16 - i * 3) * s, y - (8 + i * 12) * s); c.closePath(); c.fillStyle = '#2f5d34'; c.fill(); }
}
function kite(c: Ctx, x: number, y: number, a: number): void {
  c.save(); c.translate(x, y); c.rotate(a);
  c.beginPath(); c.moveTo(0, -22); c.lineTo(15, 0); c.lineTo(0, 26); c.lineTo(-15, 0); c.closePath(); c.fillStyle = PAL.red; c.fill(); c.lineWidth = 1.5; c.strokeStyle = PAL.ink; c.stroke();
  line(c, 0, -22, 0, 26, PAL.ink, 1); line(c, -15, 0, 15, 0, PAL.ink, 1);
  c.restore();
}
function meadow(c: Ctx, grass: string, flowers: boolean): void {
  peak(c, 150, 330, 420, 210, '#7f95ab', '#f3f6f9'); peak(c, 430, 330, 520, 260, '#6d859c', '#f3f6f9'); peak(c, 610, 330, 300, 150, '#8aa0b5', null);
  box(c, 0, 320, W, H - 320, grass);
  c.beginPath(); c.ellipse(320, 330, 420, 46, 0, 0, Math.PI * 2); c.fillStyle = grass; c.fill();
  pine(c, 70, 400, 1.6); pine(c, 130, 378, 1.1); pine(c, 575, 395, 1.5);
  if (flowers) for (let i = 0; i < 60; i++) disc(c, (i * 97) % W, 350 + ((i * 53) % 160), 3, ['#f6e58d', '#ff7979', '#ffffff', '#e056fd'][i % 4] ?? '#fff');
}
function flag(c: Ctx, x: number, y: number, k: number): void {
  line(c, x, y, x, y - 120 * k, PAL.ink, 4);
  box(c, x + 2, y - 120 * k, 66 * k, 14 * k, PAL.saffron); box(c, x + 2, y - 106 * k, 66 * k, 14 * k, PAL.white); box(c, x + 2, y - 92 * k, 66 * k, 14 * k, PAL.flagGreen);
  disc(c, x + 2 + 33 * k, y - 99 * k, 5.5 * k, 'rgba(0,0,0,0)', PAL.navy, 1.5);
}

export function drawStill(c: Ctx, key: StillKey): void {
  c.save(); c.beginPath(); c.rect(0, 0, W, H); c.clip();
  switch (key) {
    case 'story.1': sky(c, '#7fc4f0', '#d9f0ff'); meadow(c, '#6ab04c', false); kite(c, 430, 110, 0.3); line(c, 424, 132, 300, 330, 'rgba(255,255,255,0.8)', 1.5); break;
    case 'story.2': sky(c, '#f0a35e', '#f7d9a8'); meadow(c, '#5c8f3f', false); kite(c, 330, 430, 1.3); line(c, 344, 436, 420, 470, 'rgba(255,255,255,0.7)', 1.5); break;
    case 'story.3':
      sky(c, '#0b1430', '#1d2c4f'); for (let i = 0; i < 40; i++) disc(c, (i * 131) % W, (i * 71) % 220, 1.4, '#ffffff');
      c.beginPath(); c.moveTo(0, 420); c.lineTo(W, 150); c.lineTo(W, H); c.lineTo(0, H); c.closePath(); c.fillStyle = '#c9d6e6'; c.fill();
      for (let i = 0; i < 14; i++) { c.beginPath(); c.ellipse(80 + i * 40, 430 - i * 17 + (i % 2) * 10, 8, 4.5, -0.4, 0, Math.PI * 2); c.fillStyle = '#8fa3bd'; c.fill(); }
      break;
    case 'story.4':
      sky(c, '#9fd0ef', '#e6f4fb'); box(c, 0, 0, W, H, 'rgba(0,0,0,0)');
      c.beginPath(); c.moveTo(0, 0); c.lineTo(250, 0); c.lineTo(120, 200); c.lineTo(0, 260); c.closePath(); c.fillStyle = '#e8eef3'; c.fill();
      box(c, 0, 300, W, 220, '#8d9a79'); c.beginPath(); c.moveTo(0, 470); c.quadraticCurveTo(300, 330, W, 420); c.lineWidth = 16; c.strokeStyle = '#5a5f66'; c.stroke();
      for (const [x, y] of [[220, 392], [300, 378], [390, 382]] as const) box(c, x, y, 26, 12, PAL.olive, PAL.ink, 2);
      break;
    case 'story.5':
      box(c, 0, 0, W, H, '#1c2733'); box(c, 0, 380, W, 140, '#5b4027');
      box(c, 190, 200, 260, 190, PAL.oliveDark, PAL.ink, 10); box(c, 215, 225, 120, 70, '#101820', PAL.ink, 4); disc(c, 395, 250, 14, PAL.red, PAL.ink); disc(c, 395, 250, 30, 'rgba(214,48,49,0.25)');
      for (let i = 0; i < 4; i++) disc(c, 235 + i * 34, 340, 11, '#3d4a35', PAL.ink); line(c, 430, 200, 470, 80, PAL.ink, 4);
      break;
    case 'story.6': sky(c, '#b8c7d6', '#e8eef3'); peak(c, 320, 520, 760, 470, '#dfe6ec', null); peak(c, 320, 300, 220, 250, '#f4f7fa', null); box(c, 250, 400, 140, 70, PAL.snowDeep, PAL.wood, 4); c.save(); c.translate(320, 480); c.scale(1.8, 1.8); drawSoldier(c, 0, 0, -Math.PI / 2, null, false); c.restore(); break;
    case 'story.p2.1': sky(c, '#f6b26b', '#ffe6c2'); peak(c, 240, 520, 620, 380, '#eef2f6', null); flag(c, 240, 142, 1); for (const x of [470, 520, 580]) disc(c, x, 400, 5, '#ffdd59'); box(c, 400, 410, W, 110, '#3b4a5a'); break;
    case 'story.p2.2':
      sky(c, '#060b1c', '#18233f'); for (let i = 0; i < 50; i++) disc(c, (i * 137) % W, (i * 61) % 300, 1.3, '#ffffff');
      c.beginPath(); c.moveTo(0, 430); c.lineTo(160, 380); c.lineTo(330, 440); c.lineTo(520, 370); c.lineTo(W, 420); c.lineTo(W, H); c.lineTo(0, H); c.closePath(); c.fillStyle = '#0a0f1c'; c.fill();
      for (const [x, y] of [[230, 160], [400, 220]] as const) { c.beginPath(); c.ellipse(x, y, 34, 12, 0, 0, Math.PI * 2); c.fillStyle = '#111a2c'; c.fill(); line(c, x - 44, y - 16, x + 44, y - 16, '#2a3a5c', 3); line(c, x + 30, y, x + 66, y - 6, '#111a2c', 4); }
      break;
    case 'story.p2.3': sky(c, '#0d1630', '#27365c'); peak(c, 320, 520, 560, 440, '#1a2440', null); box(c, 300, 92, 40, 26, '#2b1d12', PAL.ink, 2); box(c, 312, 100, 14, 12, '#ffdd59'); disc(c, 319, 106, 40, 'rgba(255,221,89,0.18)'); break;
    case 'story.end1': sky(c, '#ffb56b', '#fff0d6'); disc(c, 320, 330, 90, '#ffd98a'); peak(c, 320, 620, 900, 330, '#f1f5f8', null); flag(c, 320, 300, 1.25); for (const dx of [-110, -60, 70, 120]) { c.save(); c.translate(320 + dx, 330); c.scale(1.5, 1.5); drawSoldier(c, 0, 0, -Math.PI / 2, dx === -110 ? null : '#ffffff', false); c.restore(); } break;
    case 'story.end2': sky(c, '#7fc4f0', '#d9f0ff'); meadow(c, '#6ab04c', true); kite(c, 400, 120, -0.2); line(c, 396, 144, 280, 340, 'rgba(255,255,255,0.8)', 1.5); c.save(); c.translate(120, 150); drawPickup(c, 'tiranga', 0, 0, 0); c.restore(); break;
  }
  c.restore();
}
