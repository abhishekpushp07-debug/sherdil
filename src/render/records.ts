import { GOLD, NIGHT, PAPER } from './cover.ts';
import { box, disc, drawEnemy, line, text, type Ctx } from './draw.ts';
import type { EnemyKind } from '../core/types.ts';

type Labels = (key: string) => string;
type TimeLabel = (seconds: number | null) => string | null;
type Lifetime = Readonly<{
  runs: number; wins: number; kills: number; seconds: number | null; winPercent: number | null;
}>;
type Campaign = Readonly<{
  stars: number; maxStars: number; missionsWon: number; missionCount: number;
}>;
type EnemyRecord = Readonly<{ kind: EnemyKind; kills: number }>;
type Chapter = Campaign & Readonly<{ part: 1 | 2 }>;
type Endless = Readonly<{ unlocked: boolean; bestSeconds: number | null }>;

const LEFT = 36;
const WIDTH = 648;
const INSET = 24;
const EDGE = '#345264';
const PANEL = '#152e3d';
const TRACK = '#2a4757';
const MUTED = '#bed1da';
const FONT = 'system-ui, "Noto Sans", "Inter", sans-serif';
const counts = new Intl.NumberFormat('en', { maximumFractionDigits: 0 });

function fitted(c: Ctx, label: string, x: number, y: number, width: number, size: number,
  color: string, align: CanvasTextAlign = 'left', bold = false): void {
  c.font = `${bold ? '700' : '500'} ${size}px ${FONT}`;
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

function enemyName(c: Ctx, name: string, x: number, y: number, w: number): void {
  c.font = `700 26px ${FONT}`;
  const split = Math.max(name.lastIndexOf(' ', name.length / 2), name.indexOf(' '));
  if (c.measureText(name).width <= w || split < 1) {
    fitted(c, name, x, y + 28, w, 26, PAPER, 'left', true);
    return;
  }
  fitted(c, name.slice(0, split), x, y + 19, w, 23, PAPER, 'left', true);
  fitted(c, name.slice(split + 1), x, y + 43, w, 23, PAPER, 'left', true);
}

export function drawEnemyRecords(c: Ctx, rows: readonly EnemyRecord[], L: Labels): void {
  c.save();
  section(c, L('records.breakdown'), 245);
  const highest = Math.max(0, ...rows.map(({ kills }) => kills));
  const icon = LEFT + 47;
  const x = LEFT + 92;
  const right = LEFT + WIDTH - INSET;
  for (const [i, { kind, kills }] of rows.entries()) {
    const y = 277 + 93 * i;
    box(c, LEFT, y, WIDTH, 81, PANEL, EDGE, 12);
    disc(c, icon, y + 41, 29, '#c7d9dd', '#527385');
    c.save();
    c.translate(icon, y + 41);
    const scale = kind === 'bunker' || kind === 'boss' ? 0.62 : 1;
    c.scale(scale, scale);
    drawEnemy(c, kind, 0, 0, 0, 1, false, false);
    c.restore();
    enemyName(c, L(`enemy.${kind}`), x, y, right - x - 218);
    fitted(c, counts.format(kills), right, y + 28, 210, 29, PAPER, 'right', true);
    progress(c, x, y + 59, right - x, kills, highest, '#92bed0');
  }
  c.restore();
}

export function drawChapterRecords(c: Ctx, chapters: readonly Chapter[], endless: Endless, L: Labels, time: TimeLabel): void {
  c.save();
  section(c, L('records.chapters'), 245);
  const x = LEFT + INSET;
  const w = WIDTH - INSET * 2;
  for (const [i, chapter] of chapters.entries()) {
    const y = 277 + 226 * i;
    box(c, LEFT, y, WIDTH, 212, PANEL, EDGE, 12);
    fitted(c, L(`menu.part${chapter.part}`), x, y + 36, w, 30, PAPER, 'left', true);
    line(c, x, y + 65, x + w, y + 65, EDGE, 2);
    fitted(c, L('records.stars'), x, y + 93, w - 164, 24, MUTED);
    fitted(c, `★  ${chapter.stars} / ${chapter.maxStars}`, x + w, y + 93, 156, 27, GOLD, 'right', true);
    progress(c, x, y + 115, w, chapter.stars, chapter.maxStars, GOLD);
    fitted(c, L('records.missionsWon'), x, y + 156, w - 164, 24, MUTED);
    fitted(c, `${chapter.missionsWon} / ${chapter.missionCount}`, x + w, y + 156, 156, 27, PAPER, 'right', true);
    progress(c, x, y + 179, w, chapter.missionsWon, chapter.missionCount, '#92bed0');
  }

  section(c, L('menu.endless'), 764);
  const y = 796;
  box(c, LEFT, y, WIDTH, 189, NIGHT, EDGE, 12);
  const best = endless.unlocked ? time(endless.bestSeconds) : null;
  const status = endless.unlocked ? L('records.unrecorded') : L('menu.endlessLock');
  fitted(c, L('records.bestTime'), x, y + 43, w, 23, MUTED);
  fitted(c, best ?? status, x, y + 112, w, best === null ? 29 : 56,
    best === null ? MUTED : GOLD, 'left', true);
  c.restore();
}

type MissionRow = {
  id: number; stars: number; bestSeconds: number | null; bestKills: number | null; unlocked: boolean;
};
export function drawMissionRecords(
  c: Ctx, rows: readonly MissionRow[], L: Labels, time: TimeLabel,
  onRow: (id: number, rect: { x: number; y: number; w: number; h: number }) => void,
): void {
  c.save();
  fitted(c, L('brief.mission'), 55, 240, 270, 22, MUTED);
  fitted(c, L('records.stars'), 374, 240, 106, 22, MUTED, 'center');
  fitted(c, L('records.fastest'), 508, 240, 124, 22, MUTED, 'center');
  fitted(c, L('brief.kills'), 659, 240, 104, 22, MUTED, 'right');
  rows.forEach((row, i) => {
    const y = 272 + i * 83;
    box(c, LEFT, y, WIDTH, 75, row.unlocked ? PANEL : NIGHT, EDGE, 10);
    const name = row.id + '. ' + L('m' + row.id + '.name');
    fitted(c, name, 53, y + 38, 260, 24, row.unlocked ? PAPER : MUTED, 'left', true);
    if (!row.unlocked) {
      fitted(c, L('records.locked'), 658, y + 38, 240, 22, MUTED, 'right');
      return;
    }
    fitted(c, '★'.repeat(row.stars) + '☆'.repeat(3 - row.stars), 374, y + 38, 105, 25, GOLD, 'center');
    fitted(c, time(row.bestSeconds) ?? '—', 508, y + 38, 118, 23, PAPER, 'center');
    fitted(c, row.bestKills === null ? '—' : counts.format(row.bestKills), 659, y + 38, 88, 23, PAPER, 'right');
    onRow(row.id, { x: LEFT, y, w: WIDTH, h: 75 });
  });
  c.restore();
}
