import type { Save } from './save.ts';
import { clamp } from '../core/geom.ts';
import { todayIst } from '../platform/clock.ts';
import { askText } from '../platform/index.ts';
import type { PagePointer } from '../platform/page.ts';
import { drawLocation } from '../render/missions.ts';
import { formatNumber } from '../render/comfort.ts';
import { NIGHT, PAPER } from '../render/cover.ts';
import { box, line, type Ctx } from '../render/primitives.ts';
import { drawScreen } from './drawScreen.ts';
import { fitText } from './fitText.ts';
import { totalStars } from './progress.ts';
import { formatBoardTime, BOARD_TABS, checkPlayerName, formatValue, newChoices, step, type BoardChoice, type BoardTab, type BoardView, type ownRow } from './records.ts';
import { SCREENS, type Box } from './screens.ts';

type Label = (key: string) => string;
type OwnRecord = ReturnType<typeof ownRow>;
export type RecordsScreenState = Readonly<{
  tab: BoardTab;
  choices: Readonly<Record<BoardTab, BoardChoice>>;
  offset: number;
  drag: Readonly<{ id: number; y: number }> | null;
}>;
export type RecordsScreenOptions = Readonly<{
  backdrop?: HTMLImageElement;
  campaign?: HTMLImageElement;
  local?: Pick<Save, 'best' | 'stars' | 'totals' | 'endlessBest'>;
  numbers?: 'latin' | 'hindi';
  notice?: string;
  focus?: number;
}>;
type RecordsTapOptions = Readonly<{
  reload?: (tab: BoardTab, choice: BoardChoice) => void;
  play?: (sound: 'tap') => void;
}>;
type RecordsTapResult = Readonly<{ state: RecordsScreenState; action: 'none' | 'reload' | 'back' | 'edit' }>;
type RecordNameEdit = { kind: 'accepted'; name: string } | { kind: 'cancel' }
  | { kind: 'refused'; reason: 'length' | 'notAllowed'; notice: string };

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
export const RECORD_LIST_BOX = area('rows: rank, name, value');
export const RECORD_OWN_BOX = area('your row');
const backBox = area('menu.back');
const listRows = { ...RECORD_LIST_BOX, y: RECORD_LIST_BOX.y + 65, h: RECORD_LIST_BOX.h - 65 };
const rowHeight = 59;
const muted = '#bed0d9';
const gold = '#f2cf98';
const indianTime = new Intl.DateTimeFormat('en-GB', { timeZone: 'Asia/Kolkata', hour: '2-digit', minute: '2-digit', hourCycle: 'h23' });
const tabGap = 8;
const tabWidth = (tabArea.w - tabGap * (BOARD_TABS.length - 1)) / BOARD_TABS.length;
const tabs = BOARD_TABS.map((tab, i) => ({
  tab, x: tabArea.x + i * (tabWidth + tabGap), y: tabArea.y, w: tabWidth, h: tabArea.h,
}));
const focusBoxes = [...tabs, leftPicker, rightPicker, RECORD_OWN_BOX, backBox];
const starsFocusBoxes = [...tabs, RECORD_OWN_BOX, backBox];

export function recordsFocusBoxes(state: RecordsScreenState): readonly Box[] {
  return state.tab === 'stars' ? starsFocusBoxes : focusBoxes;
}

export function recordsScreenNew(): RecordsScreenState {
  return {
    tab: 'time',
    choices: newChoices(),
    offset: 0,
    drag: null,
  };
}

function contains(bounds: Box, x: number, y: number): boolean {
  return x >= bounds.x && x < bounds.x + bounds.w && y >= bounds.y && y < bounds.y + bounds.h;
}

export function recordsTap(state: RecordsScreenState, x: number, y: number, hooks: RecordsTapOptions = {}): RecordsTapResult {
  if (state.drag) return { state, action: 'none' };
  if (contains(backBox, x, y)) return { state, action: 'back' };
  if (contains(RECORD_OWN_BOX, x, y)) return { state, action: 'edit' };
  const hitTab = tabs.find(bounds => contains(bounds, x, y))?.tab;
  const tab = hitTab ?? state.tab;
  const choice = state.choices[tab];
  const direction = hitTab || tab === 'stars' ? null
    : contains(leftPicker, x, y) ? -1 : contains(rightPicker, x, y) ? 1 : null;
  const next = direction === null ? choice : step(tab, choice, direction);
  if (tab === state.tab && next === choice) return { state, action: 'none' };
  const choices = next === choice ? state.choices : { ...state.choices, [tab]: next };
  hooks.play?.('tap');
  hooks.reload?.(tab, next);
  return { state: { tab, choices, offset: 0, drag: null }, action: 'reload' };
}

export function editRecordName(current: string, t: Label, ask: typeof askText = askText): RecordNameEdit {
  const text = ask(current, t('records.nameEdit'));
  if (text === null) return { kind: 'cancel' };
  const checked = checkPlayerName(text);
  if (checked.kind === 'ok') return { kind: 'accepted', name: checked.name };
  return {
    kind: 'refused', reason: checked.kind,
    notice: t(checked.kind === 'length' ? 'records.nameLength' : 'records.nameNotAllowed'),
  };
}

function maxScroll(rowCount: number): number {
  return Math.max(0, rowCount * rowHeight - listRows.h);
}

export function recordsScroll(state: RecordsScreenState, delta: number, rowCount: number): RecordsScreenState {
  if (!Number.isFinite(delta)) return state;
  const offset = clamp(state.offset + delta, 0, maxScroll(rowCount));
  return offset === state.offset ? state : { ...state, offset };
}

export function recordsPointer(state: RecordsScreenState, event: PagePointer, rowCount: number): RecordsScreenState {
  const { id, x, y, kind } = event;
  if (kind === 'down') {
    return !state.drag && contains(RECORD_LIST_BOX, x, y) ? { ...state, drag: { id, y } } : state;
  }
  if (!state.drag || state.drag.id !== id) return state;
  if (kind === 'cancel') return { ...state, drag: null };
  const next = recordsScroll(state, state.drag.y - y, rowCount);
  return { ...next, drag: kind === 'up' ? null : { id, y } };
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

type NumberStyle = NonNullable<RecordsScreenOptions['numbers']>;
function recordLine(c: Ctx, row: OwnRecord, tab: BoardTab, y: number, numbers: NumberStyle): void {
  const { x, w } = RECORD_LIST_BOX;
  const rank = row.place === null ? '—' : formatNumber(row.place, numbers);
  const value = row.value === null ? '—' : formatNumber(formatValue(tab, row.value), numbers);
  label(c, rank, { x: x + 10, y, w: 90, h: 44 }, 22, gold);
  label(c, row.name, { x: x + 111, y, w: w - 300, h: 44 }, 25, PAPER, 'left');
  label(c, value, { x: x + w - 170, y, w: 148, h: 44 }, 25, PAPER, 'right');
}

export function offlineNote(view: BoardView, t: Label): string | null {
  if (view.source === 'none') return t('records.offline');
  if (view.source !== 'cached') return null;
  const date = new Date(view.time);
  return Number.isFinite(date.getTime())
    ? `${t('records.offlineFrom')} ${todayIst(view.time)} ${indianTime.format(date)} IST`
    : t('records.offline');
}

function drawRows(c: Ctx, state: RecordsScreenState, view: BoardView, t: Label, numbers: NumberStyle): void {
  const { x, y, w, h } = RECORD_LIST_BOX;
  box(c, x, y, w, h, '#122b3aea', '#638090', 11);
  const note = offlineNote(view, t);
  if (note) label(c, formatNumber(note, numbers), { x: x + 18, y: y + 2, w: w - 36, h: 29 }, 18, muted, 'left');
  if (!view.rows.length) {
    const key = view.source === 'loading' ? 'records.loading' : 'records.noRows';
    label(c, t(key), { x: x + 30, y: y + 84, w: w - 60, h: 78 }, 26, muted);
    return;
  }
  const offset = clamp(state.offset, 0, maxScroll(view.rows.length));
  label(c, t('records.rank'), { x: x + 10, y: y + 29, w: 90, h: 31 }, 19, muted);
  label(c, t('records.player'), { x: x + 111, y: y + 29, w: 240, h: 31 }, 19, muted, 'left');
  const metric = state.tab === 'endless' ? 'time' : state.tab;
  label(c, t(`records.tab.${metric}`), { x: x + w - 170, y: y + 29, w: 148, h: 31 }, 19, muted, 'right');
  line(c, x + 16, listRows.y - 2, x + w - 16, listRows.y - 2, '#456372', 1);

  c.save();
  c.beginPath();
  c.rect(listRows.x, listRows.y, listRows.w, listRows.h);
  c.clip();
  for (let i = Math.floor(offset / rowHeight); i < view.rows.length; i++) {
    const top = listRows.y + i * rowHeight - offset;
    if (top >= y + h) break;
    const row = view.rows[i]!;
    if (i % 2 === 0) box(c, x + 12, top + 2, w - 24, rowHeight - 4, '#284552', undefined, 5);
    recordLine(c, row, state.tab, top + (rowHeight - 44) / 2, numbers);
  }
  c.restore();
  const max = maxScroll(view.rows.length);
  if (max > 0) {
    const size = Math.max(44, listRows.h * listRows.h / (max + listRows.h));
    box(c, x + w - 8, listRows.y + (listRows.h - size) * offset / max, 3, size, '#9bb2b8', undefined, 1);
  }
}

function localSummary(c: Ctx, state: RecordsScreenState, profile: NonNullable<RecordsScreenOptions['local']>,
  t: Label, numbers: NumberStyle): void {
  const { x, y, w } = RECORD_LIST_BOX;
  const mission = state.choices[state.tab];
  const stats = typeof mission === 'number' && mission > 0 ? profile.best[mission] : undefined;
  const completed = typeof mission === 'number' && (profile.stars[mission] ?? 0) > 0;
  const rows = typeof mission === 'number' && mission > 0 ? [
    [t('records.stars'), String(profile.stars[mission] ?? 0) + ' / 3'],
    [t('records.fastest'), completed && stats?.seconds ? formatBoardTime(stats.seconds) : '—'],
    [t('records.tab.kills'), stats ? String(stats.kills) : '—'],
  ] : [
    [t('records.bestTime'), profile.endlessBest ? formatBoardTime(profile.endlessBest) : '—'],
    [t('records.wins'), String(profile.totals.wins)],
    [t('records.stars'), totalStars(profile) + ' / 60'],
  ];
  label(c, t('records.yourRow'), { x: x + 25, y: y + 498, w: w - 50, h: 62 }, 30, gold);
  rows.forEach(([name, value], i) => {
    const top = y + 570 + 74 * i;
    line(c, x + 32, top, x + w - 32, top, '#3b5666', 1);
    label(c, name!, { x: x + 40, y: top, w: w - 308, h: 70 }, 26, muted, 'left');
    label(c, formatNumber(value!, numbers), { x: x + w - 270, y: top, w: 230, h: 70 }, 28, PAPER, 'right');
  });
}

function drawOwn(c: Ctx, own: OwnRecord, tab: BoardTab, t: Label, numbers: NumberStyle, notice?: string): void {
  const { x, y, w, h } = RECORD_OWN_BOX;
  box(c, x, y, w, h, '#293e44', '#b99662', 10);
  label(c, t('records.yourRow'), { x: x + 19, y: y + 5, w: 225, h: 27 }, 18, gold, 'left');
  label(c, t('records.nameEdit'), { x: x + w - 174, y: y + 5, w: 152, h: 27 }, 18, gold, 'right');
  recordLine(c, own, tab, y + 29, numbers);
  if (notice) label(c, notice, { x: 203, y: 1202, w: 478, h: 56 }, 21, PAPER, 'left');
}

export function drawRecordsScreen(c: Ctx, state: RecordsScreenState, view: BoardView, own: OwnRecord, t: Label,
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
  drawRows(c, state, view, t, options.numbers ?? 'latin');
  if (!view.rows.length && options.campaign) {
    const { x, y, w } = RECORD_LIST_BOX;
    const pick = state.choices[state.tab];
    const scene = state.tab === 'stars' ? 10 : typeof pick === 'number' ? pick : 1;
    drawLocation(c, options.campaign, scene, x + 20, y + 176, w - 40, 304);
  }
  if (!view.rows.length && options.local) localSummary(c, state, options.local, t, options.numbers ?? 'latin');
  drawOwn(c, own, state.tab, t, options.numbers ?? 'latin', options.notice);
  const focus = recordsFocusBoxes(state)[options.focus ?? -1];
  if (focus) box(c, focus.x + 4, focus.y + 4, focus.w - 8, focus.h - 8, 'transparent', '#fff2c6', 7);
  c.restore();
}
