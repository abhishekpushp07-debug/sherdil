import { BLOOM2, DT2 } from './data/index.ts';
import { WEAPONS2 } from './data/weapons.ts';
import { handsBusy } from './move.ts';
import type { Soldier } from './types.ts';

type Gun = NonNullable<Soldier['gun']>;

export function canFire(soldier: Soldier): boolean {
  return soldier.gun != null && !handsBusy(soldier) && (soldier.action ?? 'none') === 'none';
}

export function shoot(gun: Gun): void {
  const weapon = WEAPONS2[gun.id];
  if (weapon.rpm === 0 || weapon.bloom === 0) return;
  gun.bloom = Math.min(BLOOM2.cap, gun.bloom + weapon.bloom);
  gun.bloomIdleTicks = 0;
}

export function recover(gun: Gun): void {
  const { rpm, recover } = WEAPONS2[gun.id];
  if (rpm === 0 || gun.bloom <= 0) return;
  gun.bloomIdleTicks = (gun.bloomIdleTicks ?? 0) + 1;
  // Compare whole ticks before converting the per-second recovery rate.
  if (gun.bloomIdleTicks * rpm < BLOOM2.delayIntervals * 60 / DT2) return;
  gun.bloom = Math.max(0, gun.bloom - recover * DT2);
}
