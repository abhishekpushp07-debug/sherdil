import { CALIBRES, type Cal } from './data/index.ts';
import { WEAPONS2, type WeaponId2 } from './data/weapons.ts';
import type { Soldier } from './types.ts';

export { CALIBRES, type Cal };

const calibreIds = Object.keys(CALIBRES) as Cal[];

export function calOf(weaponId: WeaponId2): Cal | null {
  return WEAPONS2[weaponId].cal;
}

export function accepts(weaponId: WeaponId2, cal: Cal): boolean {
  const ownCal = calOf(weaponId);
  return ownCal !== null && ownCal === cal;
}

/** Add whole rounds up to the carry limit and return the rounds left over. */
export function addAmmo(soldier: Soldier, cal: Cal, rounds: number): number {
  if (!Number.isSafeInteger(rounds) || rounds < 0) throw new RangeError('Expected a non-negative round count');
  if (rounds === 0) return 0;

  const ammo = soldier.ammo ??= Object.fromEntries(
    calibreIds.map((id) => [id, 0]),
  ) as Record<Cal, number>;
  const accepted = Math.min(rounds, Math.max(0, CALIBRES[cal].carry - ammo[cal]));
  ammo[cal] += accepted;
  return rounds - accepted;
}

export function ammoWeight({ ammo }: Soldier): number {
  if (!ammo) return 0;

  // The table gives weights to the nearest tenth. Sum in tenths so exact
  // capacity boundaries do not depend on floating-point addition.
  const tenthsPerUnit = 10;
  let tenths = 0;
  for (const cal of calibreIds) {
    tenths += ammo[cal] * (CALIBRES[cal].weight * tenthsPerUnit);
  }
  return tenths / tenthsPerUnit;
}
