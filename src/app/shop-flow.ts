import type { UiSound } from '../audio/sfx.ts';
import type { Save, WriteResult } from './save.ts';
import { buy, ITEMS, itemState, wear, type ItemId, type ShopItem } from './shop.ts';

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

export type ShopWrite = (save: Save) => WriteResult;
export type ShopResult = Readonly<{
  flow: ShopFlow;
  save: Save;
  kind: 'stay' | 'confirm' | 'bought' | 'worn' | 'write-failed';
  sound?: Extract<UiSound, 'buy' | 'tap'>;
}>;

function writeChange(flow: ShopFlow, save: Save, next: Save, write: ShopWrite, kind: 'bought' | 'worn'): ShopResult {
  try {
    if (write(next).kind === 'ok') return { kind, flow, save: next, sound: kind === 'bought' ? 'buy' : 'tap' };
  } catch {
    // An unavailable writer leaves the live inventory unchanged.
  }
  return { kind: 'write-failed', flow, save };
}

function buyItem(flow: ShopFlow, save: Save, id: ItemId, write: ShopWrite): ShopResult {
  const result = buy(save, id);
  return result.kind === 'ok' ? writeChange(flow, save, result.save, write, 'bought') : { kind: 'stay', flow, save };
}

export function shopButtonLabel(save: Save, id: string | null): 'shop.buy' | 'shop.take' | 'shop.wear' | 'shop.worn' | null {
  if (!id) return null;
  switch (itemState(save, id).kind) {
    case 'worn': return 'shop.worn';
    case 'owned': return 'shop.wear';
    case 'no-coins': return 'shop.buy';
    case 'need-stars': return 'shop.take';
    case 'buyable': return ITEMS.find(item => item.id === id)?.coins ? 'shop.buy' : 'shop.take';
    case 'unknown': return null;
  }
}

export function shopPress(flow: ShopFlow, save: Save, id: string | null, write: ShopWrite): ShopResult {
  if (flow.confirmId !== null || !id) return { kind: 'stay', flow, save };
  const asked = shopAsk(flow, save, id);
  if (asked !== flow) return { kind: 'confirm', flow: asked, save, sound: 'tap' };
  const state = itemState(save, id);
  if (state.kind === 'owned') {
    const result = wear(save, id);
    if (result.kind === 'ok') return writeChange(flow, save, result.save, write, 'worn');
  }
  if (state.kind === 'buyable') {
    const item = ITEMS.find(candidate => candidate.id === id);
    if (item?.stars && !item.coins) return buyItem(flow, save, item.id, write);
  }
  return { kind: 'stay', flow, save };
}

export function shopConfirm(flow: ShopFlow, save: Save, write: ShopWrite): ShopResult {
  const item = shopConfirmItem(flow);
  const closed = shopCancel(flow);
  return item?.coins ? buyItem(closed, save, item.id, write) : { kind: 'stay', flow: closed, save };
}
