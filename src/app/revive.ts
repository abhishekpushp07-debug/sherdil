import { revive } from '../core/sim.ts';
import type { Vec, World } from '../core/types.ts';
import type { Ads } from '../platform/ads.ts';
import { hitTest, SCREENS } from './screens.ts';

export const REVIVE_OFFER_SECONDS = 5;
const reviveScreen = SCREENS.find(({ id }) => id === 'revive');

export type Offer =
  | { readonly kind: 'waiting'; readonly left: number }
  | { readonly kind: 'playing' }
  | { readonly kind: 'accepted' }
  | { readonly kind: 'refused' };

export function shouldOffer(world: Readonly<World>, adReady: boolean): boolean {
  return world.status === 'lost' && world.p.hp <= 0 && !world.revived && adReady;
}

export function offerStart(): Extract<Offer, { kind: 'waiting' }> {
  return { kind: 'waiting', left: REVIVE_OFFER_SECONDS };
}

export function offerTick(offer: Offer, dt: number): Offer {
  if (offer.kind !== 'waiting' || !Number.isFinite(dt) || dt <= 0) return offer;
  const left = offer.left - dt;
  return left <= 1e-9 ? { kind: 'refused' } : { kind: 'waiting', left };
}

export function offerTap(offer: Offer, point: Readonly<Vec>): Offer {
  if (offer.kind !== 'waiting' || !reviveScreen) return offer;
  switch (hitTest(reviveScreen, point.x, point.y)) {
    case 'revive.accept': return { kind: 'playing' };
    case 'revive.no': return { kind: 'refused' };
    default: return offer;
  }
}

export async function runRevive(ads: Ads, world: World): Promise<Extract<Offer, { kind: 'accepted' | 'refused' }>> {
  if (!shouldOffer(world, true)) return { kind: 'refused' };
  let earned: boolean;
  try {
    earned = (await ads.showRewarded('revive')).kind === 'earned';
  } catch {
    return { kind: 'refused' };
  }
  return earned && revive(world) ? { kind: 'accepted' } : { kind: 'refused' };
}

export function offerOutcome(offer: Offer): 'wait' | 'resume' | 'lose' {
  switch (offer.kind) {
    case 'accepted': return 'resume';
    case 'refused': return 'lose';
    case 'waiting':
    case 'playing': return 'wait';
  }
}

export function recordNow(world: Readonly<World>, decision: ReturnType<typeof offerOutcome>, done: boolean): boolean {
  return !done && world.status === 'lost' && decision === 'lose';
}
