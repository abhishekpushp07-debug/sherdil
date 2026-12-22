import type { SaathiKind } from '../core/types.ts';

export function saathiSound(kind: SaathiKind): 'fire' | 'fire_lmg' | null {
  switch (kind) {
    case 'rifle':
    case 'medic': return 'fire';
    case 'gunner': return 'fire_lmg';
    case 'marksman': return null; // Its rail event already supplies the sound.
  }
}
