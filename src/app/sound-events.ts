import { saathiSound, type SfxName } from '../audio/sfx.ts';
import type { GameEvent, Vec, WeaponId } from '../core/types.ts';

export type SoundCue = { readonly name: SfxName; readonly pos?: Readonly<Vec> };

function weaponCue(weapon: WeaponId): SoundCue | null {
  switch (weapon) {
    case 'insas': return { name: 'fire' };
    case 'lmg': return { name: 'fire_lmg' };
    case 'grenade':
    case 'mortar': return { name: 'lob' };
    case 'bayonet': return { name: 'blade' };
    case 'sniper':
    case 'bofors': return null;
  }
}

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
    case 'fire': return weaponCue(event.weapon);
    case 'rail': return { name: 'rail', pos: { ...event.a } };
    case 'boom': return { name: event.tag === 'bofors' || event.tag === 'hawai' ? 'boom_big' : 'boom', pos: { ...event.pos } };
    case 'kill': {
      const heavy = event.kind === 'bhaari' || event.kind === 'bunker' || event.kind === 'top';
      return { name: heavy ? 'kill_big' : 'kill', pos: { ...event.pos } };
    }
    case 'pickup': return null;
  }
}
