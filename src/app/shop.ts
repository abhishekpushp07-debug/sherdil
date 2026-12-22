import shop from '../../design/shop.json' with { type: 'json' };
import type { SoldierLook } from '../render/draw.ts';
import { uniformLook } from './home.ts';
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
