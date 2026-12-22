import { GOLD, NIGHT, PAPER } from '../render/cover.ts';
import { homeBar } from '../render/home.ts';
import { box, text, type Ctx } from '../render/primitives.ts';
import { formatCoins } from './economy.ts';
import type { Save } from './save.ts';
import { SCREENS, type Box } from './screens.ts';
import { totalStars, type ItemId, type ShopItem, type Tab } from './shop.ts';

export type ShopScreenState = Readonly<{ tab: Tab; selected: ItemId | null }>;
type Label = (key: string) => string;
type ShopOptions = { backdrop?: HTMLImageElement };
type ShopHit = { kind: 'tab'; tab: Tab } | { kind: 'back' };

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
export const SHOP_PREVIEW_BOX = area('soldier preview');
const tileWidth = 200;
const gap = (tabsArea.w - tabs.length * tileWidth) / (tabs.length - 1);
const tabBoxes = tabs.map((tab, column) => ({
  tab, x: tabsArea.x + column * (tileWidth + gap), y: tabsArea.y, w: tileWidth, h: tabsArea.h,
}));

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

export function shopHit(_state: ShopScreenState, x: number, y: number): ShopHit | null {
  const tab = tabBoxes.find(item => contains(item, x, y));
  if (tab) return { kind: 'tab', tab: tab.tab };
  return contains(backBox, x, y) ? { kind: 'back' } : null;
}

export function selectShopAt(state: ShopScreenState, x: number, y: number): ShopScreenState {
  const hit = shopHit(state, x, y);
  return hit?.kind === 'tab' && hit.tab !== state.tab ? shopScreenNew(hit.tab) : state;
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

export function drawShopScreen(c: Ctx, state: ShopScreenState, save: Save, t: Label, options: ShopOptions = {}): void {
  c.save();
  backdrop(c, options.backdrop);
  const stars = totalStars(save);
  homeBar(c, coinsBox, 'coins', `${t('reward.coins')} ${formatCoins(save.coins)}`, 0);
  homeBar(c, starsBox, 'stars', `${t('records.stars')} ${stars}`, stars / 60);
  text(c, t('menu.shop'), 40, 126, 38, GOLD, 'left', true);
  for (const bounds of tabBoxes) drawButton(c, bounds, t(`shop.${bounds.tab}`), bounds.tab === state.tab);
  drawButton(c, backBox, t('menu.back'));
  c.restore();
}
