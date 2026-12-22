import type { UiSound } from '../audio/sfx.ts';
import type { Save, WriteResult } from './save.ts';
import { buy, ITEMS, itemState, wear, type ItemId, type ShopItem } from './shop.ts';

type ShopNoticeKey = 'shop.noCoins' | 'shop.needStars';
type ShopRefusal = 'no-coins' | 'need-stars';
type ShopNotice = Readonly<{ key: ShopNoticeKey; untilMs: number }>;

export type ShopFlow = Readonly<{ confirmId: ItemId | null; notice: ShopNotice | null }>;

const NOTICE_MS = 2_000;

export function shopFlowNew(): ShopFlow {
  return { confirmId: null, notice: null };
}

export function shopConfirmItem(flow: ShopFlow): ShopItem | null {
  return ITEMS.find(item => item.id === flow.confirmId) ?? null;
}

export function shopAsk(flow: ShopFlow, save: Save, id: string): ShopFlow {
  if (flow.confirmId !== null) return flow;
  const item = ITEMS.find(item => item.id === id && item.coins > 0);
  return item && itemState(save, item.id).kind === 'buyable' ? { confirmId: item.id, notice: null } : flow;
}

export function shopCancel(flow: ShopFlow): ShopFlow {
  return flow.confirmId === null ? flow : { ...flow, confirmId: null };
}

export type ShopWrite = (save: Save) => WriteResult;
export type ShopResult = Readonly<{
  flow: ShopFlow;
  save: Save;
  kind: 'stay' | 'confirm' | 'bought' | 'worn' | 'locked' | 'write-failed';
  sound?: Extract<UiSound, 'buy' | 'tap' | 'locked'>;
}>;

function writeChange(flow: ShopFlow, save: Save, next: Save, write: ShopWrite, kind: 'bought' | 'worn'): ShopResult {
  try {
    if (write(next).kind === 'ok') {
      const cleared = flow.notice === null ? flow : { ...flow, notice: null };
      return { kind, flow: cleared, save: next, sound: kind === 'bought' ? 'buy' : 'tap' };
    }
  } catch {
    // An unavailable writer leaves the live inventory unchanged.
  }
  return { kind: 'write-failed', flow, save };
}

export function shopNotice(flow: ShopFlow, nowMs: number): ShopNoticeKey | null {
  const { notice } = flow;
  return notice && nowMs >= notice.untilMs - NOTICE_MS && nowMs < notice.untilMs ? notice.key : null;
}

function refuse(flow: ShopFlow, save: Save, reason: ShopRefusal, nowMs: number): ShopResult {
  const key = reason === 'no-coins' ? 'shop.noCoins' : 'shop.needStars';
  const untilMs = (Number.isFinite(nowMs) ? nowMs : 0) + NOTICE_MS;
  return { kind: 'locked', flow: { ...flow, notice: { key, untilMs } }, save, sound: 'locked' };
}

function buyItem(flow: ShopFlow, save: Save, id: ItemId, write: ShopWrite, nowMs: number): ShopResult {
  const result = buy(save, id);
  if (result.kind === 'ok') return writeChange(flow, save, result.save, write, 'bought');
  if (result.kind === 'no-coins' || result.kind === 'need-stars') return refuse(flow, save, result.kind, nowMs);
  return { kind: 'stay', flow, save };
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

export function shopPress(flow: ShopFlow, save: Save, id: string | null, write: ShopWrite, nowMs = 0): ShopResult {
  if (flow.confirmId !== null || !id) return { kind: 'stay', flow, save };
  const asked = shopAsk(flow, save, id);
  if (asked !== flow) return { kind: 'confirm', flow: asked, save, sound: 'tap' };
  const state = itemState(save, id);
  if (state.kind === 'owned') {
    const result = wear(save, id);
    if (result.kind === 'ok') return writeChange(flow, save, result.save, write, 'worn');
  }
  if (state.kind === 'no-coins' || state.kind === 'need-stars') return refuse(flow, save, state.kind, nowMs);
  if (state.kind === 'buyable') {
    const item = ITEMS.find(candidate => candidate.id === id);
    if (item?.stars && !item.coins) return buyItem(flow, save, item.id, write, nowMs);
  }
  return { kind: 'stay', flow, save };
}

export function shopConfirm(flow: ShopFlow, save: Save, write: ShopWrite, nowMs = 0): ShopResult {
  const item = shopConfirmItem(flow);
  const closed = shopCancel(flow);
  return item?.coins ? buyItem(closed, save, item.id, write, nowMs) : { kind: 'stay', flow: closed, save };
}
