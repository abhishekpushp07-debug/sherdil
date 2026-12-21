import { GOLD, NIGHT, PAPER } from './cover.ts';
import { box, line, text, type Ctx } from './draw.ts';

type Labels = (key: string) => string;
type TimeLabel = (seconds: number | null) => string | null;
type Lifetime = Readonly<{
  runs: number; wins: number; kills: number; seconds: number | null; winPercent: number | null;
}>;
type Campaign = Readonly<{
  stars: number; maxStars: number; missionsWon: number; missionCount: number;
}>;

const LEFT = 36;
const WIDTH = 648;
const INSET = 24;
const EDGE = '#345264';
const PANEL = '#152e3d';
const TRACK = '#2a4757';
const MUTED = '#bed1da';
const counts = new Intl.NumberFormat('en', { maximumFractionDigits: 0 });

function fitted(c: Ctx, label: string, x: number, y: number, width: number, size: number,
  color: string, align: CanvasTextAlign = 'left', bold = false): void {
  c.font = `${bold ? '700' : '500'} ${size}px system-ui, "Noto Sans", "Inter", sans-serif`;
  c.fillStyle = color;
  c.textAlign = align;
  c.textBaseline = 'middle';
  c.fillText(label, x, y, width);
}

function section(c: Ctx, label: string, y: number): void {
  line(c, LEFT + 2, y - 14, LEFT + 2, y + 14, GOLD, 4);
  fitted(c, label, LEFT + 17, y, WIDTH - 17, 28, PAPER, 'left', true);
}

function progress(c: Ctx, x: number, y: number, w: number, value: number, max: number, fill: string): void {
  const h = 9;
  box(c, x, y, w, h, TRACK, undefined, h / 2);
  const filled = max > 0 ? w * Math.min(1, value / max) : 0;
  if (filled > 0) box(c, x, y, filled, h, fill, undefined, Math.min(filled, h) / 2);
}

function metric(c: Ctx, label: string, value: string | null, unknown: string,
  x: number, y: number, w: number): void {
  box(c, x, y, w, 112, PANEL, EDGE, 12);
  fitted(c, label, x + INSET, y + 30, w - INSET * 2, 22, MUTED);
  fitted(c, value ?? unknown, x + INSET, y + 76, w - INSET * 2,
    value === null ? 24 : 38, value === null ? MUTED : PAPER, 'left', true);
}

function winRate(life: Lifetime): string | null {
  if (life.winPercent === null) return null;
  if (life.winPercent === 0 && life.wins > 0) return '<1%';
  if (life.winPercent === 100 && life.wins < life.runs) return '>99%';
  return `${life.winPercent}%`;
}

export function drawLifetimeRecords(c: Ctx, life: Lifetime, campaign: Campaign, L: Labels, time: TimeLabel): void {
  c.save();
  section(c, L('records.lifetime'), 245);
  const gap = 14;
  const half = (WIDTH - gap) / 2;
  const right = LEFT + half + gap;
  const unknown = L('records.unrecorded');
  metric(c, L('records.attempts'), counts.format(life.runs), unknown, LEFT, 277, half);
  metric(c, L('records.wins'), counts.format(life.wins), unknown, right, 277, half);
  metric(c, L('records.winRate'), winRate(life), unknown, LEFT, 403, half);
  metric(c, L('brief.kills'), counts.format(life.kills), unknown, right, 403, half);
  metric(c, L('records.playTime'), time(life.seconds), unknown, LEFT, 529, WIDTH);

  section(c, L('records.campaign'), 697);
  const y = 731;
  const x = LEFT + INSET;
  const w = WIDTH - INSET * 2;
  box(c, LEFT, y, WIDTH, 253, NIGHT, EDGE, 12);
  fitted(c, L('records.stars'), x, y + 37, w, 22, MUTED);
  text(c, '★', x, y + 87, 36, GOLD);
  fitted(c, `${campaign.stars} / ${campaign.maxStars}`, x + 47, y + 87, w - 47, 42, GOLD, 'left', true);
  progress(c, x, y + 123, w, campaign.stars, campaign.maxStars, GOLD);
  line(c, x, y + 162, x + w, y + 162, EDGE, 2);
  fitted(c, L('records.missionsWon'), x, y + 200, w - 164, 24, PAPER);
  fitted(c, `${campaign.missionsWon} / ${campaign.missionCount}`, x + w, y + 200, 156, 28, PAPER, 'right', true);
  c.restore();
}
