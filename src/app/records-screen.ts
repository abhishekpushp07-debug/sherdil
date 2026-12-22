import type { BoardRow } from '../platform/net.ts';
import { NIGHT, PAPER } from '../render/cover.ts';
import { box, line, type Ctx } from '../render/primitives.ts';
import { drawScreen } from './drawScreen.ts';
import { fitText } from './fitText.ts';
import { BOARD_CHOICES, BOARD_TABS, type BoardChoice, type BoardTab } from './records.ts';
import { SCREENS, type Box } from './screens.ts';

type Label = (key: string) => string;
type RecordsBoardView = Readonly<{ source: 'fresh' | 'cached' | 'none' | 'loading'; time: number | null; rows: readonly BoardRow[] }>;
type OwnRecord = Readonly<{ name: string; value: number | null; place: number | null }>;
export type RecordsScreenState = Readonly<{
  tab: BoardTab;
  choices: Readonly<Record<BoardTab, BoardChoice>>;
  offset: number;
  drag: Readonly<{ id: number; y: number }> | null;
}>;
export type RecordsScreenOptions = Readonly<{
  backdrop?: HTMLImageElement;
  numbers?: 'latin' | 'hindi';
  notice?: string;
}>;

const screen = SCREENS.find(row => row.id === 'records');
if (!screen) throw new Error('Missing records screen');
const chrome = { ...screen, elements: screen.elements.filter(row => row.kind === 'text' || row.kind === 'button') };

function area(content: string): Box {
  const row = screen?.elements.find(el => el.content === content);
  if (!row) throw new Error(`Missing records area ${content}`);
  const { x, y, w, h } = row;
  return { x, y, w, h };
}

const tabArea = area('4 tabs');
const picker = area('mission picker');
const leftPicker = { x: picker.x, y: picker.y, w: 62, h: picker.h };
const rightPicker = { ...leftPicker, x: picker.x + picker.w - leftPicker.w };
const tabGap = 8;
const tabWidth = (tabArea.w - tabGap * (BOARD_TABS.length - 1)) / BOARD_TABS.length;
const tabs = BOARD_TABS.map((tab, i) => ({
  tab, x: tabArea.x + i * (tabWidth + tabGap), y: tabArea.y, w: tabWidth, h: tabArea.h,
}));

export function recordsScreenNew(): RecordsScreenState {
  return {
    tab: 'time',
    choices: { time: BOARD_CHOICES.time[0]!, kills: BOARD_CHOICES.kills[0]!, endless: 'week', stars: 0 },
    offset: 0,
    drag: null,
  };
}

function label(c: Ctx, value: string, bounds: Box, base: number, color: string, align: 'left' | 'right' | 'center' = 'center'): void {
  const font = (size: number) => `700 ${size}px system-ui, "Noto Sans Devanagari", "Noto Sans", "Inter", sans-serif`;
  const fit = fitText((line, size) => {
    c.font = font(size);
    return c.measureText(line).width;
  }, value, bounds.w, base);
  const x = align === 'center' ? bounds.x + bounds.w / 2 : align === 'right' ? bounds.x + bounds.w : bounds.x;
  c.font = font(fit.size);
  c.fillStyle = color;
  c.textAlign = align;
  c.textBaseline = 'middle';
  c.fillText(value, x, bounds.y + bounds.h / 2, bounds.w);
}

function backdrop(c: Ctx, image?: HTMLImageElement): void {
  box(c, 0, 0, 720, 1280, NIGHT);
  const width = image?.naturalWidth || image?.width || 0;
  const height = image?.naturalHeight || image?.height || 0;
  if (!image || !width || !height) return;
  const end = 484;
  const scale = Math.max(720 / width, end / height);
  const cropW = 720 / scale, cropH = end / scale;
  c.drawImage(image, (width - cropW) / 2, (height - cropH) * 0.38, cropW, cropH, 0, 0, 720, end);
  const fade = c.createLinearGradient(0, 0, 0, end);
  fade.addColorStop(0, '#0b1d2987');
  fade.addColorStop(0.5, '#0b1d2968');
  fade.addColorStop(1, NIGHT);
  c.fillStyle = fade;
  c.fillRect(0, 0, 720, end);
}

function arrow(c: Ctx, bounds: Box, direction: 1 | -1): void {
  const { x, y, w, h } = bounds;
  box(c, x, y, w, h, '#204155', '#67858d', 9);
  const cx = x + w / 2, cy = y + h / 2;
  line(c, cx - direction * 5, cy - 10, cx + direction * 6, cy, PAPER, 3);
  line(c, cx + direction * 6, cy, cx - direction * 5, cy + 10, PAPER, 3);
}

function drawPicker(c: Ctx, state: RecordsScreenState, t: Label): void {
  if (state.tab === 'stars') return;
  const choice = state.choices[state.tab];
  const key = typeof choice === 'number' ? `m${choice}.name` : choice === 'week' ? 'records.week' : 'records.allTime';
  box(c, picker.x, picker.y, picker.w, picker.h, '#142f40ee', '#4e6c7d', 10);
  arrow(c, leftPicker, -1);
  arrow(c, rightPicker, 1);
  label(c, t(key), { x: picker.x + 74, y: picker.y, w: picker.w - 148, h: picker.h }, 29, PAPER);
}

export function drawRecordsScreen(c: Ctx, state: RecordsScreenState, _view: RecordsBoardView, _own: OwnRecord, t: Label,
  options: RecordsScreenOptions = {}): void {
  c.save();
  backdrop(c, options.backdrop);
  box(c, 40, 18, 640, 71, '#132b3be8', '#57707f', 12);
  drawScreen(c, chrome, t, { heading: 'menu.records',
    palette: { text: PAPER, button: '#152e40', buttonEdge: '#557181', row: NIGHT, rowEdge: NIGHT } });
  for (const entry of tabs) {
    const active = entry.tab === state.tab;
    box(c, entry.x, entry.y, entry.w, entry.h, active ? '#e2bd83' : '#163143', active ? '#ffe2ad' : '#517180', 9);
    label(c, t(`records.tab.${entry.tab}`), { x: entry.x + 8, y: entry.y, w: entry.w - 16, h: entry.h }, 27, active ? NIGHT : PAPER);
  }
  drawPicker(c, state, t);
  c.restore();
}
