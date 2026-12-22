import type { PickupKind, SaathiKind } from '../core/types.ts';

export function saathiSound(kind: SaathiKind): 'fire' | 'fire_lmg' | null {
  switch (kind) {
    case 'rifle':
    case 'medic': return 'fire';
    case 'gunner': return 'fire_lmg';
    case 'marksman': return null; // Its rail event already supplies the sound.
  }
}

export function pickupSound(kind: PickupKind): 'gussa' | 'tiranga' | 'plane' | 'flare' | 'pickup' | 'josh' {
  switch (kind) {
    case 'gussa':
    case 'tiranga':
    case 'josh': return kind;
    case 'hawai': return 'plane';
    case 'roshni': return 'flare';
    case 'dawai':
    case 'goli': return 'pickup';
  }
}
