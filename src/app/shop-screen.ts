import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { drawPreview } from '../render/draw.ts';
import { homeBar } from '../render/home.ts';
import { lookFor, type Look } from '../render/look.ts';
import { box, disc, text, type Ctx } from '../render/primitives.ts';
import { formatCoins } from './economy.ts';
import { fitText } from './fitText.ts';
import type { Save } from './save.ts';
import { SCREENS, type Box } from './screens.ts';
import { ITEMS, itemState, totalStars, type ItemId, type ShopItem, type Tab } from './shop.ts';

export type ShopScreenState = Readonly<{ tab: Tab; selected: ItemId | null }>;
type Label = (key: string) => string;
export type ShopOptions = {
  sheet?: HTMLImageElement;
  backdrop?: HTMLImageElement;
  preview?: (c: Ctx, bounds: Box, look: Look, tab: Tab, nowMs: number) => void;
  nowMs?: number;
  action?: Readonly<{ label: string; enabled?: boolean }> | null;
  notice?: string;
  confirm?: Readonly<{ title: string; detail: string; accept: string; cancel: string }>;
};
type ShopHit = { kind: 'tab'; tab: Tab } | { kind: 'item'; id: ItemId } | { kind: 'back' } | { kind: 'action' };

const tabs = ['uniforms', 'guns', 'helmets'] as const;
const shop = SCREENS.find(screen => screen.id === 'shop');
function area(content: string): Box {
  const entry = shop?.elements.find(element => element.content === content);
  if (!entry) throw new Error(`Missing shop area ${content}`);
  const { x, y, w, h } = entry;
  return { x, y, w, h };
}

const coinsBox = area('coins'), starsBox = area('stars'), tabsArea = area('3 tabs');
const gridArea = area('grid of items, 3 columns, 200 x 190');
const backBox = area('menu.back');
const actionBox = area('value:shopAction');
export const SHOP_PREVIEW_BOX = area('soldier preview');
export const SHOP_CONFIRM_BOXES = {
  panel: { x: 72, y: 432, w: 576, h: 398 },
  cancel: { x: 122, y: 716, w: 222, h: 74 },
  accept: { x: 376, y: 716, w: 222, h: 74 },
} as const;
const tileWidth = 200;
const gap = (tabsArea.w - tabs.length * tileWidth) / (tabs.length - 1);
const tabBoxes = tabs.map((tab, column) => ({
  tab, x: tabsArea.x + column * (tileWidth + gap), y: tabsArea.y, w: tileWidth, h: tabsArea.h,
}));
const slots = { uniforms: 'uniform', guns: 'gun', helmets: 'helmet' } as const;
const defaultWearing = { uniform: 'jungle', gun: 'steel', helmet: 'standard' };
const catalogue = new Map<string, ShopItem>(ITEMS.map(item => [item.id, item]));

export function previewWearing(wearing: Readonly<Save['wearing']>, id: string | null): Save['wearing'] {
  const item = id === null ? undefined : catalogue.get(id);
  return item ? { ...wearing, [slots[item.tab]]: item.rowId } : { ...wearing };
}

const tileLooks = new Map(ITEMS.map(item => [item.id, lookFor(previewWearing(defaultWearing, item.id))]));

export function gridBoxes(items: readonly ShopItem[]): (Box & { id: ItemId })[] {
  const columns = 3, tileHeight = 150, rows = 4;
  const columnGap = (gridArea.w - tileWidth * columns) / (columns - 1);
  const rowGap = (gridArea.h - tileHeight * rows) / (rows - 1);
  return items.map(({ id }, index) => ({
    id,
    x: gridArea.x + (index % columns) * (tileWidth + columnGap),
    y: Math.round(gridArea.y + Math.floor(index / columns) * (tileHeight + rowGap)),
    w: tileWidth, h: tileHeight,
  }));
}

function contains(box: Box, x: number, y: number): boolean {
  return x >= box.x && x < box.x + box.w && y >= box.y && y < box.y + box.h;
}

export function shopScreenNew(tab: Tab = 'uniforms'): ShopScreenState {
  return { tab, selected: null };
}

export function shopHit(state: ShopScreenState, x: number, y: number): ShopHit | null {
  const tab = tabBoxes.find(item => contains(item, x, y));
  if (tab) return { kind: 'tab', tab: tab.tab };
  if (contains(backBox, x, y)) return { kind: 'back' };
  if (state.selected && contains(actionBox, x, y)) return { kind: 'action' };
  const tile = gridBoxes(ITEMS.filter(item => item.tab === state.tab)).find(box => contains(box, x, y));
  return tile ? { kind: 'item', id: tile.id } : null;
}

export function shopConfirmHit(x: number, y: number): 'confirm' | 'cancel' | null {
  if (contains(SHOP_CONFIRM_BOXES.accept, x, y)) return 'confirm';
  return contains(SHOP_CONFIRM_BOXES.cancel, x, y) ? 'cancel' : null;
}

export function selectShopAt(state: ShopScreenState, x: number, y: number): ShopScreenState {
  const hit = shopHit(state, x, y);
  if (hit?.kind === 'tab' && hit.tab !== state.tab) return shopScreenNew(hit.tab);
  if (hit?.kind === 'item' && hit.id !== state.selected) return { ...state, selected: hit.id };
  return state;
}

function backdrop(c: Ctx, image?: HTMLImageElement): void {
  box(c, 0, 0, 720, 1280, NIGHT);
  const width = image?.naturalWidth || image?.width || 0;
  const height = image?.naturalHeight || image?.height || 0;
  if (!image || !width || !height) return;
  const visible = 530;
  const scale = Math.max(720 / width, visible / height);
  const cropW = 720 / scale, cropH = visible / scale;
  c.drawImage(image, (width - cropW) / 2, (height - cropH) * 0.4, cropW, cropH, 0, 0, 720, visible);
  const shade = c.createLinearGradient(0, 0, 0, visible);
  shade.addColorStop(0, '#0b1d2960');
  shade.addColorStop(0.48, '#0b1d2924');
  shade.addColorStop(1, NIGHT);
  c.fillStyle = shade;
  c.fillRect(0, 0, 720, visible);
}

function fitted(c: Ctx, label: string, bounds: Box, base: number, color: string, align: 'left' | 'center' = 'center'): void {
  const measure = (word: string, size: number): number => {
    c.font = `700 ${size}px system-ui, "Noto Sans Devanagari", "Noto Sans", "Inter", sans-serif`;
    return c.measureText(word).width;
  };
  let shape = fitText(measure, label, bounds.w, base);
  while (shape.lines.length * shape.size * 1.18 > bounds.h && shape.size > 12) {
    shape = fitText(measure, label, bounds.w, shape.size - 1);
  }
  const step = shape.size * 1.18;
  const first = bounds.y + (bounds.h - step * (shape.lines.length - 1)) / 2;
  const x = align === 'left' ? bounds.x : bounds.x + bounds.w / 2;
  for (const [i, line] of shape.lines.entries()) text(c, line, x, first + i * step, shape.size, color, align, true);
}

function drawButton(c: Ctx, bounds: Box, label: string, selected = false): void {
  const { x, y, w, h } = bounds;
  const surface = selected ? '#e4bc7c' : '#152d3d';
  box(c, x, y, w, h, surface, selected ? '#ffe0a0' : '#577080', 9);
  fitted(c, label, { x: x + 12, y: y + 6, w: w - 24, h: h - 12 }, 27, selected ? NIGHT : PAPER);
}

function drawShopPreview(c: Ctx, look: Look, tab: Tab, { preview, nowMs = 0 }: ShopOptions): void {
  const { x, y, w, h } = SHOP_PREVIEW_BOX;
  c.save();
  c.beginPath();
  c.roundRect(x, y, w, h, 16);
  c.clip();
  if (preview) preview(c, SHOP_PREVIEW_BOX, look, tab, nowMs);
  else {
    const snow = c.createLinearGradient(x, y, x, y + h);
    snow.addColorStop(0, '#547280');
    snow.addColorStop(1, '#e0ecee');
    c.fillStyle = snow;
    c.fillRect(x, y, w, h);
    drawPreview(c, x + w / 2, y + 170, look);
  }
  c.restore();
  box(c, x, y, w, h, 'transparent', '#b6b7a4', 16);
}

function lock(c: Ctx, x: number, y: number): void {
  c.beginPath();
  c.arc(x, y - 4, 5, Math.PI, 0);
  c.strokeStyle = '#b8c8d0';
  c.lineWidth = 2.2;
  c.stroke();
  box(c, x - 7, y - 4, 14, 11, '#b8c8d0', undefined, 2);
  disc(c, x, y + 1, 1.6, '#1c3140');
}

function drawTile(c: Ctx, item: ShopItem, bounds: Box, save: Save, t: Label, selected: boolean, sheet?: HTMLImageElement): void {
  const { x, y, w, h } = bounds;
  const { kind } = itemState(save, item.id);
  const locked = kind === 'no-coins' || kind === 'need-stars';
  const inset = selected ? 4 : 1;
  const center = x + w / 2;
  box(c, x, y, w, h, selected ? '#e6bd83' : '#405c6d', undefined, 10);
  box(c, x + inset, y + inset, w - inset * 2, h - inset * 2, locked ? '#132a39' : '#1a3546', undefined, 8);
  if (sheet && sheet.naturalWidth === 864 && sheet.naturalHeight === 720) {
    const slot = ITEMS.indexOf(item);
    const sx = (slot % 6)*144, sy = Math.floor(slot/6)*144;
    const gun = item.tab === 'guns';
    const size = gun ? 142 : 76;
    c.save();
    c.beginPath();
    c.roundRect(center-size/2, y+6, size, 72, gun ? 10 : 18);
    c.clip();
    const shade = c.createLinearGradient(0,y+6,0,y+78);
    shade.addColorStop(0,gun ? '#849da6' : '#658495');
    shade.addColorStop(1,gun ? '#527180' : '#203b4c');
    c.fillStyle = shade;
    c.fillRect(center-size/2,y+6,size,72);
    c.drawImage(sheet,sx+1,sy+1,142,142,center-size/2,y+42-size/2,size,size);
    c.restore();
  } else {
    disc(c, center, y + 47, 33, locked ? '#657c87' : '#90a8b4');
    c.save();
    c.translate(center, y + 47);
    c.scale(0.22, 0.22);
    drawPreview(c, 0, 0, tileLooks.get(item.id));
    c.restore();
  }
  if (locked) lock(c, x + w - 21, y + 24);
  fitted(c, item.name, { x: x + 10, y: y + 78, w: w - 20, h: 36 }, 23, PAPER);
  const caption = kind === 'worn' || kind === 'owned' ? t(`shop.${kind}`)
    : item.stars > 0 ? `${item.stars} ${t(locked ? 'shop.needStars' : 'records.stars')}`
      : `${formatCoins(item.coins)} ${t('reward.coins')}`;
  fitted(c, caption, { x: x + 10, y: y + 113, w: w - 20, h: 31 }, 20, locked ? '#c1d0d7' : GOLD);
}

function drawConfirmation(c: Ctx, confirm: NonNullable<ShopOptions['confirm']>): void {
  const { panel, accept, cancel } = SHOP_CONFIRM_BOXES;
  box(c, 0, 0, 720, 1280, '#07121ad7');
  box(c, panel.x, panel.y, panel.w, panel.h, '#142b3b', '#c9a776', 20);
  fitted(c, confirm.title, { x: 110, y: 484, w: 500, h: 70 }, 37, GOLD);
  fitted(c, confirm.detail, { x: 120, y: 568, w: 480, h: 112 }, 27, PAPER);
  drawButton(c, cancel, confirm.cancel);
  drawButton(c, accept, confirm.accept, true);
}

export function drawShopScreen(c: Ctx, state: ShopScreenState, save: Save, t: Label, options: ShopOptions = {}): void {
  c.save();
  backdrop(c, options.backdrop);
  const stars = totalStars(save);
  homeBar(c, coinsBox, 'coins', `${t('reward.coins')} ${formatCoins(save.coins)}`, 0);
  homeBar(c, starsBox, 'stars', `${t('records.stars')} ${stars}`, stars / 60);
  box(c, 25, 101, 170, 53, '#102532cc', undefined, 8);
  fitted(c, t('menu.shop'), { x: 40, y: 103, w: 147, h: 49 }, 38, PAPER, 'left');
  drawShopPreview(c, lookFor(previewWearing(save.wearing, state.selected)), state.tab, options);
  for (const bounds of tabBoxes) drawButton(c, bounds, t(`shop.${bounds.tab}`), bounds.tab === state.tab);
  const items = ITEMS.filter(item => item.tab === state.tab);
  for (const [index, bounds] of gridBoxes(items).entries()) {
    drawTile(c, items[index]!, bounds, save, t, bounds.id === state.selected, options.sheet);
  }
  drawButton(c, backBox, t('menu.back'));
  if (state.selected && options.action) {
    drawButton(c, actionBox, options.action.label, options.action.enabled !== false);
  }
  if (options.notice) fitted(c, options.notice, { x: 192, y: 1170, w: 195, h: 78 }, 21, '#d5dfe2');
  if (options.confirm) drawConfirmation(c, options.confirm);
  c.restore();
}
