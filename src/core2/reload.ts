import { DT2, RELOAD_STAGE2 } from './data/index.ts';
import { WEAPONS2, type WeaponId2 } from './data/weapons.ts';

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
