import { defaultFireMode2, WEAPONS2, type WeaponId2 } from './data/weapons.ts';
import type { Gun2, Soldier } from './types.ts';

function loadedGun(id: Exclude<WeaponId2, 'khukri'>): Gun2 {
  const mode = defaultFireMode2(id);
  if (mode === null) throw new Error(`Starting gun ${id} requires a fire mode`);
  return { id, mode, bloom: 0, cooldown: 0, mag: WEAPONS2[id].mag };
}

export function startingSlots(): Required<Pick<Soldier, 'hand' | 'gun' | 'stowed'>> {
  return {
    hand: 'long0',
    gun: loadedGun('insas'),
    // The khukri is always present, but never occupies a firearm record.
    stowed: { long0: null, long1: null, side: loadedGun('pistol'), khukri: null },
  };
}
