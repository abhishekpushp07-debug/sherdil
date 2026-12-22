import { BLOOM2, DT2 } from './data/index.ts';
import { WEAPONS2 } from './data/weapons.ts';
import { handsBusy } from './move.ts';
import type { Soldier, World2 } from './types.ts';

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

function settleTicks(gun: Gun): number {
  return Math.ceil(WEAPONS2[gun.id].settle / DT2);
}

export function updateSettle({ soldier, tick }: World2): void {
  const { aim, gun } = soldier;
  if (!aim) return;

  const { target } = aim;
  const alreadyUpdated = aim.settleTick === tick;
  aim.settleTick = tick;
  if (!gun || target === null || !canFire(soldier)) {
    aim.settle = gun && target !== null ? settleTicks(gun) : 0;
    delete aim.settleTarget;
    delete aim.settleWeapon;
    return;
  }

  if (aim.settleTarget !== target || aim.settleWeapon !== gun.id) {
    aim.settleTarget = target;
    aim.settleWeapon = gun.id;
    aim.settle = settleTicks(gun);
  }
  if (!alreadyUpdated && aim.settle > 0) aim.settle -= 1;
}

export function ready({ soldier }: World2): boolean {
  const { aim, gun } = soldier;
  return Boolean(aim && gun && aim.target !== null && aim.target === aim.settleTarget
    && gun.id === aim.settleWeapon && aim.settle === 0 && canFire(soldier));
}
