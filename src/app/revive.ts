import type { World } from '../core/types.ts';

export const REVIVE_OFFER_SECONDS = 5;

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
