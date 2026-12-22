import shop from '../../design/shop.json' with { type: 'json' };
import type { SoldierLook } from '../render/draw.ts';
import { uniformLook } from './home.ts';
import { totalStars } from './progress.ts';
import { spendCoins, type Save } from './save.ts';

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
  if (item.coins && (!Number.isSafeInteger(save.coins) || save.coins < item.coins)) return { kind: 'no-coins' };
  return { kind: 'buyable' };
}

export type BuyResult = { kind: 'ok'; save: Save }
  | { kind: 'owned' | 'no-coins' | 'need-stars' | 'unknown' };

export function buy(save: Save, id: string): BuyResult {
  const state = itemState(save, id);
  if (state.kind === 'worn') return { kind: 'owned' };
  if (state.kind !== 'buyable') return state;
  const { tab, rowId, coins } = byId.get(id)!;
  const paid = coins ? spendCoins(save, coins) : { kind: 'ok', save } as const;
  if (paid.kind === 'short') return { kind: 'no-coins' };
  const owned = { ...save.owned, [tab]: [...save.owned[tab], rowId] };
  return { kind: 'ok', save: { ...paid.save, owned } };
}

export type WearResult = { kind: 'ok'; save: Save } | { kind: 'not-owned' | 'unknown' };

export function wear(save: Save, id: string): WearResult {
  const item = byId.get(id);
  if (!item) return { kind: 'unknown' };
  if (!owns(save, item)) return { kind: 'not-owned' };
  const wearing = { ...save.wearing, [slot[item.tab]]: item.rowId };
  return { kind: 'ok', save: { ...save, wearing } };
}
