import { DT2, RELOAD_STAGE2 } from './data/index.ts';
import { WEAPON_BELT2, WEAPON_CHAMBER2, WEAPON_PER_ROUND2, WEAPONS2, type WeaponId2 } from './data/weapons.ts';
import type { World2 } from './types.ts';

export type ReloadStage = 'start' | 'mid' | 'end';

export function reloadTicks(id: WeaponId2): number {
  return Math.ceil(WEAPONS2[id].reload / DT2);
}

// Both boundaries count from the start so rounding cannot lengthen the reload.
export function reloadStage(totalTicks: number, ticksLeft: number): ReloadStage {
  const elapsed = totalTicks - ticksLeft;
  if (elapsed >= Math.ceil(totalTicks * RELOAD_STAGE2.end)) return 'end';
  if (elapsed >= Math.ceil(totalTicks * RELOAD_STAGE2.mid)) return 'mid';
  return 'start';
}

export function startReload({ soldier, events }: World2): void {
  const { gun, ammo, action } = soldier;
  if (!gun || !ammo || soldier.hp <= 0 || (action ?? 'none') !== 'none') return;
  const { cal, mag } = WEAPONS2[gun.id];
  if (!cal || ammo[cal] <= 0 || (gun.mag ?? mag) >= mag) return;
  soldier.action = { k: 'reload', stage: 'start', ticksLeft: reloadTicks(gun.id) };
  events.push({ type: 'reload_start', weapon: gun.id });
}

// The phase 9 roll entry calls this before replacing the action.
export function cancelReload({ soldier, events }: World2): boolean {
  const { action, gun } = soldier;
  if (typeof action !== 'object' || action.k !== 'reload') return false;
  // Exactly half is still cancellable. The next elapsed tick commits a belt.
  if (gun && WEAPON_BELT2[gun.id] && action.ticksLeft * 2 < reloadTicks(gun.id)) return false;

  soldier.action = 'none';
  if (gun) events.push({ type: 'reload_cancel', weapon: gun.id });
  return true;
}

export function advanceReload({ soldier, events }: World2): void {
  const { action, gun, ammo } = soldier;
  if (typeof action !== 'object' || action.k !== 'reload') return;
  if (!gun || !ammo) {
    soldier.action = 'none';
    return;
  }

  action.ticksLeft -= 1;
  if (action.ticksLeft > 0) {
    const stage = reloadStage(reloadTicks(gun.id), action.ticksLeft);
    if (stage === 'mid' && action.stage === 'start') events.push({ type: 'reload_mid', weapon: gun.id });
    action.stage = stage;
    return;
  }

  soldier.action = 'none';
  const { cal, mag } = WEAPONS2[gun.id];
  if (!cal || gun.mag === undefined) return;
  const capacity = mag + (WEAPON_CHAMBER2[gun.id] && gun.mag > 0 ? 1 : 0);
  const perRound = WEAPON_PER_ROUND2[gun.id];
  const rounds = Math.max(0, Math.min(capacity - gun.mag, ammo[cal], perRound ? 1 : capacity));
  gun.mag += rounds;
  ammo[cal] -= rounds;
  if (perRound && gun.mag < capacity && ammo[cal] > 0) {
    soldier.action = { k: 'reload', stage: 'start', ticksLeft: reloadTicks(gun.id) };
    return;
  }
  events.push({ type: 'reload_done', weapon: gun.id });
}
