import type { UiSound } from '../audio/sfx.ts';
import type { Save } from './save.ts';
import type { Controller } from './router.ts';
import type { ShopWrite } from './shop-flow.ts';
import { drawShopScreen, selectShopAt, shopHit, shopScreenNew, type ShopOptions } from './shop-screen.ts';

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

export function createShopController({ getSave, t, invalidate, dismiss, backdrop, preview }: ShopControllerOptions): Controller {
  let state = shopScreenNew();

  return {
    enter() {
      state = shopScreenNew();
      invalidate();
    },
    leave() { dismiss(); },
    action(content, x, y) {
      if (content === 'menu.back') return pop;
      if (content !== 'shop.touch' || x === undefined || y === undefined) return stay;
      if (shopHit(state, x, y)?.kind === 'back') return pop;
      const next = selectShopAt(state, x, y);
      if (next !== state) {
        state = next;
        invalidate();
      }
      return stay;
    },
    draw(c, nowMs) {
      drawShopScreen(c, state, getSave(), t, {
        nowMs, ...(backdrop && { backdrop }), ...(preview && { preview }),
      });
    },
  };
}
