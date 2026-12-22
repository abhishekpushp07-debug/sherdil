import type { Save } from './save.ts';
import { ITEMS, itemState, type ItemId, type ShopItem } from './shop.ts';

export type ShopFlow = Readonly<{ confirmId: ItemId | null }>;

export function shopFlowNew(): ShopFlow {
  return { confirmId: null };
}

export function shopConfirmItem(flow: ShopFlow): ShopItem | null {
  return ITEMS.find(item => item.id === flow.confirmId) ?? null;
}

export function shopAsk(flow: ShopFlow, save: Save, id: string): ShopFlow {
  if (flow.confirmId !== null) return flow;
  const item = ITEMS.find(item => item.id === id && item.coins > 0);
  return item && itemState(save, item.id).kind === 'buyable' ? { confirmId: item.id } : flow;
}

export function shopCancel(flow: ShopFlow): ShopFlow {
  return flow.confirmId === null ? flow : { ...flow, confirmId: null };
}
