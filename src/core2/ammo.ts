import type { Cal } from './data/index.ts';
import { WEAPONS2, type WeaponId2 } from './data/weapons.ts';

export { CALIBRES, type Cal } from './data/index.ts';

export function calOf(weaponId: WeaponId2): Cal | null {
  return WEAPONS2[weaponId].cal;
}

export function accepts(weaponId: WeaponId2, cal: Cal): boolean {
  const ownCal = calOf(weaponId);
  return ownCal !== null && ownCal === cal;
}
