import { REVIVE_OFFER_SECONDS, type Offer } from '../app/revive.ts';
import { SCREENS } from '../app/screens.ts';
import type { Ctx } from '../render/primitives.ts';
import { drawRevive } from '../render/revive.ts';

export type ReviveScreen = { at: 'revive'; offer: Offer; last: number | null; frozen: number };

const elements = SCREENS.find(({ id }) => id === 'revive')!.elements;
const area = (content: string) => elements.find(e => e.content === content)!;
export const reviveLayout = {
  panel: area('dim panel'), title: area('result.revive'), ring: area('countdown ring'),
  accept: area('revive.accept'), refuse: area('revive.no'),
};

export function drawChance(c: Ctx, screen: ReviveScreen, dev: boolean, L: (key: string) => string): void {
  const pending = screen.offer.kind === 'playing';
  const left = screen.frozen;
  drawRevive(c, reviveLayout, left / REVIVE_OFFER_SECONDS, left, {
    title: L(pending ? 'revive.pending' : dev ? 'result.revive' : 'revive.offline'),
    accept: L(pending ? 'revive.safe' : dev ? 'revive.accept' : 'revive.rise'),
    refuse: pending ? '…' : L('revive.no'),
  });
}
