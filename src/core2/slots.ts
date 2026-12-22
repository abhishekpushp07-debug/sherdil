import { clamp, lerp } from '../core/geom.ts';
import { DT2, HEAVY_WEAPON_WEIGHT2, PLAYER2 } from './data/index.ts';
import { defaultFireMode2, WEAPONS2, type WeaponId2 } from './data/weapons.ts';
import { cancelReload } from './reload.ts';
import type { Gun2, Input2, Slot2, Soldier, World2 } from './types.ts';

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

const longSlots = ['long0', 'long1'] as const;
const sideSlots = ['side'] as const;

function carriedGuns({ gun, stowed }: Soldier) {
  return [gun, stowed?.long0, stowed?.long1, stowed?.side];
}

export function updateHeavy(soldier: Soldier): void {
  soldier.heavy = carriedGuns(soldier).some((gun) => gun != null && WEAPONS2[gun.id].weight >= HEAVY_WEAPON_WEIGHT2);
}

type FirearmSlot = Exclude<Slot2, 'khukri'>;

export function findGunSlot(soldier: Soldier, gun: Gun2, replace = false) {
  const { hand, stowed } = soldier;
  if (!hand || !stowed || !Object.hasOwn(WEAPONS2, gun.id)) return null;
  const { cls } = WEAPONS2[gun.id];
  if (cls === 'melee' || carriedGuns(soldier).includes(gun)) return null;

  const candidates = cls === 'pistol' ? sideSlots : longSlots;
  const contents = (slot: FirearmSlot) => slot === hand ? soldier.gun : stowed[slot];
  const empty = candidates.find((slot) => contents(slot) == null);
  const slot = empty ?? (replace ? candidates.find((slot) => slot === hand) ?? candidates[0] : undefined);
  return slot ? { slot, previous: contents(slot) ?? null } : null;
}

/** Copy a firearm into a slot chosen by findGunSlot. */
export function storeGun(soldier: Soldier, slot: FirearmSlot, gun: Gun2): void {
  if (slot === soldier.hand) soldier.gun = { ...gun };
  else if (soldier.stowed) soldier.stowed[slot] = { ...gun };
  updateHeavy(soldier);
}

/** Store a copy of a firearm in an empty slot that accepts its class. */
export function putGun(soldier: Soldier, gun: Gun2): boolean {
  const destination = findGunSlot(soldier, gun);
  if (!destination) return false;
  storeGun(soldier, destination.slot, gun);
  return true;
}

/** Move slot contents when a selection is committed. Swap timing is handled separately. */
export function selectSlot(soldier: Soldier, slot: Slot2): boolean {
  const { hand, stowed, gun } = soldier;
  if (!hand || !stowed || hand === slot) return false;

  const next = stowed[slot];
  if (slot !== 'khukri' && !next) return false;
  if (hand !== 'khukri') stowed[hand] = gun ?? null;
  stowed[slot] = null;
  soldier.hand = slot;
  soldier.gun = next;
  return true;
}

export function swapSeconds(weight: number): number {
  const light = WEAPONS2.pistol.weight;
  const heavy = WEAPONS2.rocket.weight;
  const fraction = clamp((weight - light) / (heavy - light), 0, 1);
  const [quickest, slowest] = PLAYER2.swap;
  return lerp(quickest, slowest, fraction);
}

export function swapTicks(drawn: WeaponId2): number {
  return Math.ceil(swapSeconds(WEAPONS2[drawn].weight) / DT2);
}

export function startSwap(world: World2, to: Input2['swap']): void {
  const { soldier } = world;
  const { action, hand, stowed } = soldier;
  if (!to || !hand || !stowed || to === hand || !Object.hasOwn(stowed, to)) return;

  const drawn = to === 'khukri' ? 'khukri' : stowed[to]?.id;
  if (!drawn || !Object.hasOwn(WEAPONS2, drawn)) return;
  if ((action ?? 'none') !== 'none' && !cancelReload(world)) return;
  soldier.action = { k: 'swap', to, ticksLeft: swapTicks(drawn) };
}

export function advanceSwap(soldier: Soldier): boolean {
  const { action } = soldier;
  if (typeof action !== 'object' || action.k !== 'swap') return false;

  action.ticksLeft -= 1;
  if (action.ticksLeft > 0) return false;
  soldier.action = 'none';
  return selectSlot(soldier, action.to);
}

/** React only to the last round fired this tick, after its target has taken damage. */
export function drawOnDry(world: World2): void {
  if (!world.settings.autoSidearm) return;
  const { hand, gun, aim, stowed, action } = world.soldier;
  if ((hand !== 'long0' && hand !== 'long1') || gun?.mag !== 0 || (action ?? 'none') !== 'none') return;
  const pistol = stowed?.side;
  if (!pistol || WEAPONS2[pistol.id].cls !== 'pistol' || (pistol.mag ?? 0) <= 0) return;
  const target = aim?.target;
  if (target == null || !world.visible.includes(target)) return;
  if (!world.events.some(e => e.type === 'dry' && e.weapon === gun.id)) return;
  if (!world.foes.some(foe => foe.id === target && foe.hp > 0 && !foe.surrendered)) return;
  startSwap(world, 'side');
}
