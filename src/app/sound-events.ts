import { saathiSound, type SfxName } from '../audio/sfx.ts';
import type { GameEvent, Vec } from '../core/types.ts';

export type SoundCue = { readonly name: SfxName; readonly pos?: Readonly<Vec> };

export function soundFor(event: GameEvent): SoundCue | null {
  switch (event.type) {
    case 'hurt': return { name: 'hurt' };
    case 'levelup': return { name: 'levelup' };
    case 'flare': return { name: 'flare' };
    case 'radio': return { name: 'radio' };
    case 'goal': return { name: 'goal' };
    case 'end': return { name: event.won ? 'win' : 'lose' };
    case 'saathi': {
      const name = saathiSound(event.kind);
      return name ? { name } : null;
    }
    case 'fire':
    case 'rail':
    case 'boom':
    case 'kill':
    case 'pickup': return null;
  }
}
