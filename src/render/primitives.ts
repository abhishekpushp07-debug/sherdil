// Shared canvas operations and palette for the field, menus and headless renderers.
export type Ctx = CanvasRenderingContext2D;

export const PAL = {
  snow: '#e8eef3', snowShade: '#d9e2ea', snowDeep: '#c7d3de', voidBlue: '#33475b',
  rock: '#7d8791', rockDark: '#5b646d', rockLight: '#a3adb6',
  olive: '#4f6b3a', oliveDark: '#34482a', skin: '#c99a6b', gun: '#22262b',
  foe: '#8a6f4d', foeDark: '#4a3a28', foeFast: '#7a2e2e', foeSteel: '#d0d5da', foeHeavy: '#3d3d46', foeSniper: '#39472f', foeCap: '#2a3523', foeGun: '#5c5340',
  foeRotor: 'rgba(60,70,80,0.55)', foeLamp: '#ffeac9',
  foeBoss: '#5a3b2e', foeBeret: '#7b1e1e', foeShield: '#526d84',
  blood: '#9b1c1c', bloodDark: '#5e0f0f',
  josh: '#f39c12', red: '#d63031', green: '#27ae60', white: '#ffffff', ink: '#1c2530',
  rail: '#fff3b0', saffron: '#ff9933', flagGreen: '#138808', navy: '#000080',
  warn: 'rgba(214,48,49,0.9)', ours: 'rgba(243,156,18,0.9)', night: 'rgba(8,14,30,0.86)',
  bag: '#c9b48a', bagDark: '#9c8963', wood: '#6b4a2f', burnt: '#2b2623', ice: 'rgba(170,215,240,0.55)',
} as const;

// ---- tiny helpers ----
export function disc(c: Ctx, x: number, y: number, r: number, fill: string, stroke?: string, lw = 2): void {
  c.beginPath(); c.arc(x, y, r, 0, Math.PI * 2); c.fillStyle = fill; c.fill();
  if (stroke) { c.lineWidth = lw; c.strokeStyle = stroke; c.stroke(); }
}
export function box(c: Ctx, x: number, y: number, w: number, h: number, fill: string, stroke?: string, r = 0): void {
  c.beginPath();
  if (r > 0) c.roundRect(x, y, w, h, r); else c.rect(x, y, w, h);
  c.fillStyle = fill; c.fill();
  if (stroke) { c.lineWidth = 2; c.strokeStyle = stroke; c.stroke(); }
}
export function line(c: Ctx, x1: number, y1: number, x2: number, y2: number, color: string, lw: number): void {
  c.beginPath(); c.moveTo(x1, y1); c.lineTo(x2, y2); c.lineWidth = lw; c.strokeStyle = color; c.lineCap = 'round'; c.stroke();
}
export function text(c: Ctx, s: string, x: number, y: number, size: number, color: string, align: CanvasTextAlign = 'left', bold = false): void {
  c.font = `${bold ? '700' : '500'} ${size}px system-ui, "Noto Sans Devanagari", "Noto Sans", "Inter", sans-serif`;
  c.fillStyle = color; c.textAlign = align; c.textBaseline = 'middle'; c.fillText(s, Math.round(x), Math.round(y));
}
/** Cheap repeatable noise in 0..1 from two integers. Used for snow patches and rock shapes. */
export function hash(a: number, b: number): number {
  let h = (Math.imul(a | 0, 374761393) + Math.imul(b | 0, 668265263)) | 0;
  h = Math.imul(h ^ (h >>> 13), 1274126177);
  return ((h ^ (h >>> 16)) >>> 0) / 4294967296;
}
