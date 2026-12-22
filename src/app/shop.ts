import shop from '../../design/shop.json' with { type: 'json' };
import type { SoldierLook } from '../render/draw.ts';
import { uniformLook } from './home.ts';
import { totalStars } from './progress.ts';
import type { Save } from './save.ts';

// Resolve a worn uniform, sharing the home portrait's fallback.
export function uniformColors(save: Pick<Save, 'wearing'>): SoldierLook {
  return uniformLook(save.wearing.uniform);
}

export type Tab = 'uniforms' | 'guns' | 'helmets';
export type ItemId = `${Tab}:${string}`;
export type ShopItem = Readonly<{
  id: ItemId;
  tab: Tab;
  rowId: string;
  name: string;
  coins: number;
  stars: number;
}>;

// Snow and gold recur across tabs. Only the plain row id goes into a save.
const tabs: readonly Tab[] = ['uniforms', 'guns', 'helmets'];
export const ITEMS: readonly ShopItem[] = Object.freeze(tabs.flatMap(tab =>
  shop[tab].map(({ id, name, coins, stars }): ShopItem =>
    Object.freeze({ id: `${tab}:${id}`, tab, rowId: id, name, coins, stars }))));

export { totalStars };

type Inventory = Pick<Save, 'owned' | 'wearing' | 'coins' | 'stars'>;
export type ItemState = { kind: 'worn' } | { kind: 'owned' } | { kind: 'buyable' }
  | { kind: 'no-coins' } | { kind: 'need-stars' } | { kind: 'unknown' };

const byId = new Map<string, ShopItem>(ITEMS.map(item => [item.id, item]));
const slot = { uniforms: 'uniform', guns: 'gun', helmets: 'helmet' } as const;

function owns(save: Inventory, item: ShopItem): boolean {
  const owned = save.owned?.[item.tab];
  return (item.coins === 0 && item.stars === 0)
    || (Array.isArray(owned) && owned.includes(item.rowId));
}

export function itemState(save: Inventory, id: string): ItemState {
  const item = byId.get(id);
  if (!item) return { kind: 'unknown' };
  if (owns(save, item)) {
    return save.wearing?.[slot[item.tab]] === item.rowId ? { kind: 'worn' } : { kind: 'owned' };
  }
  if (item.stars && (!save.stars || totalStars(save) < item.stars)) return { kind: 'need-stars' };
  if (item.coins && save.coins < item.coins) return { kind: 'no-coins' };
  return { kind: 'buyable' };
}
