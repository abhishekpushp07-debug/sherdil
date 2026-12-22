import { clamp } from '../core/geom.ts';
import type { PagePointer } from '../platform/page.ts';
import { formatNumber } from '../render/comfort.ts';
import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { drawMedalIcon, type MedalFamily } from '../render/medal-icon.ts';
import { box, text, type Ctx } from '../render/primitives.ts';
import { fitText } from './fitText.ts';
import { MEDALS, type Medal, type MedalId } from './medals.ts';
import type { Save } from './save.ts';
import { SCREENS, type Box } from './screens.ts';

const screen = SCREENS.find(row => row.id === 'medals');
function area(content: string): Box {
  const row = screen?.elements.find(el => el.content === content);
  if (!row) throw new Error(`Missing medal screen area ${content}`);
  const { x, y, w, h } = row;
  return { x, y, w, h };
}

const titleBox = area('menu.medals');
export const MEDALS_LIST_BOX = area('grid, 2 columns, 310 x 120');
export const MEDALS_BACK_BOX = area('menu.back');
const cellWidth = 310, cellHeight = 120, gutter = 10, stride = cellHeight + gutter;
const rows = Math.ceil(MEDALS.length / 2);
export const MEDALS_SCROLL_MAX = Math.max(0, rows * stride - gutter - MEDALS_LIST_BOX.h);
const cold = '#c4d3dc';
const deep = '#102535';

export type MedalProgress = Readonly<{ have: number; need: number }>;
export type MedalScrollState = Readonly<{ offset: number; drag: Readonly<{ id: number; y: number; x: number; origin: number; card: MedalId | null }> | null }>;
export type MedalScreenOptions = Readonly<{
  scroll?: number;
  backdrop?: HTMLImageElement;
  progress?: (id: MedalId) => MedalProgress | null;
}>;

function bounded(offset: number): number {
  return Number.isFinite(offset) ? clamp(offset, 0, MEDALS_SCROLL_MAX) : 0;
}

export function medalsScrollNew(): MedalScrollState {
  return { offset: 0, drag: null };
}

export function scrollMedals(state: MedalScrollState, delta: number): MedalScrollState {
  if (!Number.isFinite(delta)) return state;
  const offset = bounded(state.offset + delta);
  return offset === state.offset ? state : { ...state, offset };
}

function contains(box: Box, x: number, y: number): boolean {
  return x >= box.x && x < box.x + box.w && y >= box.y && y < box.y + box.h;
}

export function medalsBackHit(x: number, y: number): boolean {
  return contains(MEDALS_BACK_BOX, x, y);
}

export function medalsPointer(state: MedalScrollState, event: PagePointer): MedalScrollState {
  const { kind, id, x, y } = event;
  if (kind === 'down') {
    return !state.drag && contains(MEDALS_LIST_BOX, x, y) ? { ...state, drag: { id, x, y, origin: y, card: medalAt(x, y, state.offset) } } : state;
  }
  if (!state.drag || state.drag.id !== id) return state;
  if (kind === 'cancel') return { ...state, drag: null };
  const offset = bounded(state.offset + state.drag.y - y);
  const { origin, x: start, card } = state.drag;
  const moved = Math.hypot(x - start, y - origin) > 14;
  return { offset, drag: kind === 'up' ? null : { ...state.drag, y, card: moved ? null : card } };
}

export function medalCellBox(index: number, offset = 0): Box {
  const { x, y, w } = MEDALS_LIST_BOX;
  return {
    x: x + (index % 2) * (w - cellWidth), y: y + Math.floor(index / 2) * stride - offset,
    w: cellWidth, h: cellHeight,
  };
}

type Label = (key: string) => string;
type Profile = Pick<Save, 'medals' | 'lang' | 'comfort'>;
const dateEn = new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'UTC' });
const dateHi = new Intl.DateTimeFormat('hi-IN', { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'UTC' });

function medalDate(date: string, profile: Profile, t: Label): string {
  const day = Date.parse(date.slice(0, 10) + 'T00:00:00Z');
  if (!Number.isFinite(day)) return t('medals.earned');
  return formatNumber((profile.lang === 1 ? dateHi : dateEn).format(day), profile.comfort.numbers);
}

function fitted(c: Ctx, value: string, bounds: Box, base: number, color: string, align: 'left' | 'right' | 'center' = 'left'): void {
  const measure = (word: string, size: number): number => {
    c.font = `700 ${size}px system-ui, "Noto Sans Devanagari", "Noto Sans", "Inter", sans-serif`;
    return c.measureText(word).width;
  };
  let layout = fitText(measure, value, bounds.w, base);
  while (layout.lines.length * layout.size * 1.16 > bounds.h && layout.size > 12) {
    layout = fitText(measure, value, bounds.w, layout.size - 1);
  }
  const step = layout.size * 1.16;
  const y = bounds.y + (bounds.h - step * (layout.lines.length - 1)) / 2;
  const x = align === 'left' ? bounds.x : align === 'right' ? bounds.x + bounds.w : bounds.x + bounds.w / 2;
  for (const [i, label] of layout.lines.entries()) text(c, label, x, y + i * step, layout.size, color, align, true);
}

function drawBackdrop(c: Ctx, image?: HTMLImageElement): void {
  box(c, 0, 0, 720, 1280, NIGHT);
  const w = image?.naturalWidth || image?.width || 0, h = image?.naturalHeight || image?.height || 0;
  if (!image || !w || !h) return;
  const lower = 455;
  const scale = Math.max(720 / w, lower / h);
  const cropW = 720 / scale, cropH = lower / scale;
  c.drawImage(image, (w - cropW) / 2, (h - cropH) * 0.38, cropW, cropH, 0, 0, 720, lower);
  const dim = c.createLinearGradient(0, 0, 0, lower);
  dim.addColorStop(0, '#0b1d2997'); dim.addColorStop(0.4, '#0b1d296f'); dim.addColorStop(1, NIGHT);
  c.fillStyle = dim;
  c.fillRect(0, 0, 720, lower);
}

export function medalFamily(id: MedalId): MedalFamily {
  if (/^(dher_|bunker_|sniper_|top_|drone_|bhaari_|tez_|boss_)/.test(id)) return 'target';
  if (id.startsWith('endless_') || id === 'tezi_10') return 'clock';
  if (id.startsWith('roz_') || id === 'azaadi' || id === 'gantantra' || id === 'vijay_diwas' || id === 'shraddhanjali') return 'calendar';
  if (id.startsWith('insas_') || id === 'sirf_insas' || id === 'teen_ustaad') return 'weapon';
  if (id.startsWith('toli_') || id === 'poori_toli' || id === 'akela' || id === 'kandha' || id === 'do_kandhe') return 'squad';
  if (id === 'bina_kharonch' || id === 'ek_saans' || id === 'sehatmand_10' || id === 'pul_band'
    || id === 'patthar_se_bache' || id === 'andhere_ka_raja' || id === 'ghere_se_bahar') return 'shield';
  return 'star';
}

function drawCell(c: Ctx, item: Medal, bounds: Box, profile: Profile, t: Label, progress: MedalProgress | null): void {
  const { x, y, w, h } = bounds;
  const date = profile.medals[item.id];
  box(c, x, y, w, h, date ? '#253733f8' : '#172d3cf8', date ? '#a58c62' : '#405968', 9);
  drawMedalIcon(c, x + 36, y + 55, medalFamily(item.id), !!date);
  const labelX = x + 72, labelWidth = w - 86;
  fitted(c, t(`medal.name.${item.id}`), { x: labelX, y: y + 7, w: labelWidth, h: 41 }, 23, date ? GOLD : PAPER);
  const detail = date ? medalDate(date, profile, t) : formatNumber(t(`medal.how.${item.id}`), profile.comfort.numbers);
  fitted(c, detail, { x: labelX, y: y + 47, w: labelWidth, h: 46 }, 19, cold);
  const width = progress ? 97 : labelWidth;
  box(c, labelX, y + 101, width, 6, '#4b6672', undefined, 3);
  const fill = date ? 1 : progress && progress.need > 0 ? clamp(progress.have / progress.need, 0, 1) : 0;
  if (fill > 0) box(c, labelX, y + 101, width * fill, 6, date ? GOLD : '#9cb8bf', undefined, 3);
  if (progress) {
    const count = formatNumber(`${formatNumber(progress.have, 'latin')} / ${formatNumber(progress.need, 'latin')}`, profile.comfort.numbers);
    fitted(c, count, { x: labelX + 102, y: y + 94, w: labelWidth - 102, h: 23 }, 15, cold, 'right');
  }
}

export function drawMedalsScreen(c: Ctx, profile: Profile, t: Label, options: MedalScreenOptions = {}): void {
  const { backdrop, progress } = options;
  const offset = bounded(options.scroll ?? 0);
  const { x, y, w, h } = MEDALS_LIST_BOX;
  c.save();
  drawBackdrop(c, backdrop);
  box(c, 30, 16, 660, 75, '#102536e8', '#5c6b70', 12);
  fitted(c, t('menu.medals'), { ...titleBox, y: 24, w: 375 }, 39, PAPER);
  const earned = MEDALS.filter(row => !!profile.medals[row.id]).length;
  const numbers = formatNumber(`${earned} / ${MEDALS.length}`, profile.comfort.numbers);
  fitted(c, `${numbers} ${t('medals.earned')}`, { x: 445, y: 27, w: 215, h: 54 }, 23, GOLD, 'right');

  c.save();
  c.beginPath();
  c.rect(x, y, w, h);
  c.clip();
  const first = Math.max(0, Math.floor(offset / stride) * 2);
  for (let i = first; i < MEDALS.length; i++) {
    const item = MEDALS[i]!, bounds = medalCellBox(i, offset);
    if (bounds.y >= y + h) break;
    drawCell(c, item, bounds, profile, t, progress?.(item.id) ?? null);
  }
  c.restore();

  if (MEDALS_SCROLL_MAX > 0) {
    const thumb = Math.max(48, h * h / (h + MEDALS_SCROLL_MAX));
    box(c, x + w + 12, y, 5, h, '#254251', undefined, 2);
    box(c, x + w + 12, y + (h - thumb) * offset / MEDALS_SCROLL_MAX, 5, thumb, '#b5a17e', undefined, 2);
  }
  const back = MEDALS_BACK_BOX;
  box(c, back.x, back.y, back.w, back.h, deep, '#67808a', 9);
  fitted(c, t('menu.back'), { x: back.x + 10, y: back.y + 5, w: back.w - 20, h: back.h - 10 }, 26, PAPER, 'center');
  c.restore();
}

// Select by the same boxes used by the clipped list. A cancelled swipe
// cannot become a tap even if it finishes on its starting row.
export function medalAt(x: number, y: number, offset: number): MedalId | null {
  if (!contains(MEDALS_LIST_BOX, x, y)) return null;
  const index = Math.floor((y - MEDALS_LIST_BOX.y + bounded(offset)) / stride) * 2
    + Number(x >= MEDALS_LIST_BOX.x + MEDALS_LIST_BOX.w / 2);
  return contains(medalCellBox(index, offset), x, y) ? MEDALS[index]?.id ?? null : null;
}

export function medalTap(state: MedalScrollState, event: PagePointer): MedalId | null {
  const held = state.drag;
  if (!held || !held.card || held.id !== event.id || event.kind !== 'up') return null;
  if (Math.hypot(event.x - held.x, event.y - held.origin) > 14) return null;
  return medalAt(event.x, event.y, state.offset) === held.card ? held.card : null;
}

// This is a read-only explanation. Coin credit belongs to the original event.
export function drawMedalDetail(c: Ctx, id: MedalId, profile: Profile, t: Label, progress: MedalProgress | null): void {
  const item = MEDALS.find(m => m.id === id)!;
  const date = profile.medals[id], digits = profile.comfort.numbers;
  const line = (value: string, y: number, h: number, size: number, color = PAPER) =>
    fitted(c, formatNumber(value, digits), { x: 98, y, w: 524, h }, size, color, 'center');
  box(c, 0, 0, 720, 1280, '#03101cdd');
  box(c, 58, 245, 604, 790, '#142b3b', date ? GOLD : '#7895a4', 22);
  c.save();
  c.translate(360, 377);
  c.scale(3.2, 3.2);
  drawMedalIcon(c, 0, 0, medalFamily(item.id), !!date);
  c.restore();
  line(t('medal.name.' + id), 482, 104, 45);
  line(t('medal.how.' + id), 590, 146, 33, cold);
  if (date) line(t('medals.earned') + '  ·  ' + medalDate(date, profile, t), 738, 60, 28, GOLD);
  else if (progress) line(progress.have + ' / ' + progress.need, 738, 60, 30);
  line(item.coins + ' ' + t('reward.coins'), 800, 68, 38, GOLD);
  box(c, 174, 902, 372, 88, '#e6bc78', undefined, 11);
  line(t('menu.ok'), 902, 88, 33, NIGHT);
}
