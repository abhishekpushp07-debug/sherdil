import type { UiSound } from '../audio/sfx.ts';
import { formatNumber } from '../render/comfort.ts';
import type { Save } from './save.ts';
import type { Controller } from './router.ts';
import { shopButtonLabel, shopCancel, shopConfirm, shopConfirmItem, shopFlowNew, shopPress, type ShopResult, type ShopWrite } from './shop-flow.ts';
import { drawShopScreen, selectShopAt, shopConfirmHit, shopHit, shopScreenNew, type ShopOptions } from './shop-screen.ts';

export type ShopControllerOptions = {
  getSave(): Save;
  /** Persists next and publishes it to getSave on success. */
  write: ShopWrite;
  t(key: string): string;
  routeSound(name: Extract<UiSound, 'tap' | 'buy' | 'locked'>): void;
  invalidate(): void;
  dismiss(): void;
  backdrop?: HTMLImageElement;
  preview?: ShopOptions['preview'];
  schedule?(run: () => void, delayMs: number): () => void;
};

const stay = { kind: 'stay' } as const;
const pop = { kind: 'pop' } as const;

export function createShopController({
  getSave, write, t, invalidate, dismiss, backdrop, preview,
}: ShopControllerOptions): Controller {
  let state = shopScreenNew();
  let flow = shopFlowNew();

  function present(result: ShopResult): void {
    flow = result.flow;
    invalidate();
  }

  function back() {
    if (flow.confirmId === null) return pop;
    flow = shopCancel(flow);
    invalidate();
    return stay;
  }

  return {
    enter() {
      state = shopScreenNew();
      flow = shopFlowNew();
      invalidate();
    },
    leave() { dismiss(); },
    action(content, x, y, nowMs = 0) {
      if (content === 'menu.back') return back();
      if (content !== 'shop.touch' || x === undefined || y === undefined) return stay;
      if (flow.confirmId !== null) {
        const hit = shopConfirmHit(x, y);
        if (hit === 'cancel') return back();
        if (hit === 'confirm') present(shopConfirm(flow, getSave(), write, nowMs));
        return stay;
      }

      const hit = shopHit(state, x, y);
      if (hit?.kind === 'back') return back();
      if (hit?.kind === 'action') {
        present(shopPress(flow, getSave(), state.selected, write, nowMs));
        return stay;
      }
      const next = selectShopAt(state, x, y);
      if (next !== state) {
        state = next;
        invalidate();
      }
      return stay;
    },
    draw(c, nowMs) {
      const save = getSave();
      const action = shopButtonLabel(save, state.selected);
      const item = shopConfirmItem(flow);
      const options: ShopOptions = { nowMs, ...(backdrop && { backdrop }), ...(preview && { preview }) };
      if (action) options.action = { label: t(action), enabled: action !== 'shop.worn' };
      if (item) {
        const cost = formatNumber(item.coins, save.comfort.numbers);
        options.confirm = {
          title: t('shop.confirm'),
          detail: `${item.name} · ${cost} ${t('reward.coins')}`,
          accept: t('menu.yes'),
          cancel: t('shop.cancel'),
        };
      }
      drawShopScreen(c, state, save, t, options);
    },
  };
}
