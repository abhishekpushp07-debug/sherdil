import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { drawPreview } from '../render/draw.ts';
import { homeBar } from '../render/home.ts';
import { lookFor, type Look } from '../render/look.ts';
import { box, disc, text, type Ctx } from '../render/primitives.ts';
import { formatCoins } from './economy.ts';
import type { Save } from './save.ts';
import { SCREENS, type Box } from './screens.ts';
import { ITEMS, itemState, totalStars, type ItemId, type ShopItem, type Tab } from './shop.ts';

export type ShopScreenState = Readonly<{ tab: Tab; selected: ItemId | null }>;
type Label = (key: string) => string;
export type ShopOptions = {
  backdrop?: HTMLImageElement;
  preview?: (c: Ctx, bounds: Box, look: Look) => void;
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

function drawButton(c: Ctx, bounds: Box, label: string, selected = false): void {
  const { x, y, w, h } = bounds;
  const surface = selected ? '#e4bc7c' : '#152d3d';
  box(c, x, y, w, h, surface, selected ? '#ffe0a0' : '#577080', 9);
  text(c, label, x + w / 2, y + h / 2, 27, selected ? NIGHT : PAPER, 'center', true);
}

function drawShopPreview(c: Ctx, look: Look, preview: ShopOptions['preview']): void {
  const { x, y, w, h } = SHOP_PREVIEW_BOX;
  c.save();
  c.beginPath();
  c.roundRect(x, y, w, h, 16);
  c.clip();
  if (preview) preview(c, SHOP_PREVIEW_BOX, look);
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

function drawTile(c: Ctx, item: ShopItem, bounds: Box, save: Save, t: Label, selected: boolean): void {
  const { x, y, w, h } = bounds;
  const { kind } = itemState(save, item.id);
  const locked = kind === 'no-coins' || kind === 'need-stars';
  const inset = selected ? 4 : 1;
  const center = x + w / 2;
  box(c, x, y, w, h, selected ? '#e6bd83' : '#405c6d', undefined, 10);
  box(c, x + inset, y + inset, w - inset * 2, h - inset * 2, locked ? '#132a39' : '#1a3546', undefined, 8);
  disc(c, center, y + 47, 33, locked ? '#657c87' : '#90a8b4');
  c.save();
  c.translate(center, y + 47);
  c.scale(0.22, 0.22);
  drawPreview(c, 0, 0, tileLooks.get(item.id));
  c.restore();
  if (locked) lock(c, x + w - 21, y + 24);
  text(c, item.name, center, y + 96, 23, PAPER, 'center', true);
  const caption = kind === 'worn' || kind === 'owned' ? t(`shop.${kind}`)
    : item.stars > 0 ? `${item.stars} ${t(locked ? 'shop.needStars' : 'records.stars')}`
      : `${formatCoins(item.coins)} ${t('reward.coins')}`;
  text(c, caption, center, y + 126, 20, locked ? '#c1d0d7' : GOLD, 'center', true);
}

export function drawShopScreen(c: Ctx, state: ShopScreenState, save: Save, t: Label, options: ShopOptions = {}): void {
  c.save();
  backdrop(c, options.backdrop);
  const stars = totalStars(save);
  homeBar(c, coinsBox, 'coins', `${t('reward.coins')} ${formatCoins(save.coins)}`, 0);
  homeBar(c, starsBox, 'stars', `${t('records.stars')} ${stars}`, stars / 60);
  text(c, t('menu.shop'), 40, 126, 38, GOLD, 'left', true);
  drawShopPreview(c, lookFor(previewWearing(save.wearing, state.selected)), options.preview);
  for (const bounds of tabBoxes) drawButton(c, bounds, t(`shop.${bounds.tab}`), bounds.tab === state.tab);
  const items = ITEMS.filter(item => item.tab === state.tab);
  for (const [index, bounds] of gridBoxes(items).entries()) {
    drawTile(c, items[index]!, bounds, save, t, bounds.id === state.selected);
  }
  drawButton(c, backBox, t('menu.back'));
  c.restore();
}
