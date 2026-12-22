import type { World } from '../core/types.ts';

export function shouldOffer(world: Readonly<World>, adReady: boolean): boolean {
  return world.status === 'lost' && world.p.hp <= 0 && !world.revived && adReady;
}
