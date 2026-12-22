import { dist, lerp } from '../core/geom.ts';
import { rnd, rndRange } from '../core/rng.ts';
import { actionAllowsAim, forgetDeadFoe, hitChance, sightLimit } from './aim.ts';
import { BLOOM2, DT2, eyeOf, LOW_MAG_FRACTION2, MISS_RADIUS } from './data/index.ts';
import { fireModes2, WEAPONS2 } from './data/weapons.ts';
import { bulletPath, crossing } from './los.ts';
import { handsBusy } from './move.ts';
import { cancelReload } from './reload.ts';
import type { Foe, Input2, Soldier, World2 } from './types.ts';

type Gun = NonNullable<Soldier['gun']>;

function canSettle(soldier: Soldier): boolean {
  return soldier.gun != null && !handsBusy(soldier) && actionAllowsAim(soldier);
}

export function canFire(soldier: Soldier): boolean {
  return canSettle(soldier) && ((soldier.action ?? 'none') === 'none' || (soldier.gun?.mag ?? 0) > 0);
}

export function setFireMode({ soldier }: World2, { mode }: Input2): void {
  const { gun } = soldier;
  if (!gun || mode == null || mode === gun.mode || !fireModes2(gun.id).includes(mode)) return;
  gun.mode = mode;
  gun.burstShots = 0;
  gun.cooldown = 0;
}

export function shoot(gun: Gun): void {
  const weapon = WEAPONS2[gun.id];
  if (weapon.rpm === 0) return;
  gun.shotsFired = (gun.shotsFired ?? 0) + 1;
  if (weapon.bloom === 0) return;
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

/** Advance one trigger tick, including recovery. Cooldown is in seconds. */
export function cadence(gun: Gun, held = true, afterShot?: () => boolean): number {
  const { rpm, burst } = WEAPONS2[gun.id];
  recover(gun);
  gun.cooldown -= DT2;
  if (!held || rpm === 0) {
    gun.cooldown = Math.max(0, gun.cooldown);
    gun.burstShots = 0;
    return 0;
  }

  let rounds = 0;
  // A shot exactly on the tick's upper boundary belongs to the following tick.
  while (gun.cooldown < -Number.EPSILON) {
    shoot(gun);
    rounds++;
    gun.burstShots = gun.mode === 'burst' ? (gun.burstShots ?? 0) + 1 : 0;
    if (gun.mode === 'single' || gun.burstShots >= burst[0]) {
      gun.burstShots = 0;
      gun.cooldown += burst[1];
    } else {
      gun.cooldown += 60 / rpm;
    }
    if (afterShot && !afterShot()) break;
  }
  gun.cooldown = Math.max(0, gun.cooldown);
  return rounds;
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
  if (!gun || target === null || !canSettle(soldier)) {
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

/** Resolve a round after cadence has fired it. */
export function resolveShot(world: World2, gun: Gun, foe: Foe, chance: number): void {
  const { events, rng, soldier } = world;
  const weapon = gun.id, target = foe.id;
  const from = { ...soldier.pos }, to = { ...foe.pos };
  const { dmg, pen, noise } = WEAPONS2[weapon];
  events.push(
    { type: 'shot', weapon, from, to, target },
    { type: 'noise', pos: { ...from }, radius: noise },
  );
  // A shot always draws for accuracy. A scattered miss also draws angle and distance.
  if (rnd(rng) < chance) {
    const path = bulletPath(world, from, eyeOf(soldier), to, eyeOf(foe), pen);
    if (path.blocked) {
      const blockerId = path.crossed.at(-1);
      const blocker = world.cover.find(({ id }) => id === blockerId);
      const contact = blocker && crossing(from, to, blocker.shape);
      if (!blocker || contact == null) throw new Error('Blocked bullet path has no cover contact');
      const at = { x: lerp(from.x, to.x, contact), y: lerp(from.y, to.y, contact) };
      events.push(
        { type: 'miss', weapon, target, at },
        { type: 'impact', pos: { ...at }, material: blocker.material },
      );
      return;
    }

    const damage = dmg * path.scale;
    foe.hp = Math.max(0, foe.hp - damage);
    events.push({ type: 'hit', weapon, target, at: { ...foe.pos }, damage });
    if (foe.hp === 0) {
      events.push({ type: 'kill', weapon, target, at: { ...foe.pos } });
      forgetDeadFoe(world, target);
    }
  } else {
    const angle = rnd(rng) * 2 * Math.PI;
    const radius = rndRange(rng, MISS_RADIUS.min, MISS_RADIUS.max);
    const at = { x: foe.pos.x + radius * Math.cos(angle), y: foe.pos.y + radius * Math.sin(angle) };
    events.push(
      { type: 'miss', weapon, target, at },
      { type: 'impact', pos: { ...at }, material: 'ground' },
    );
  }
}

export function runGun(world: World2, input: Input2, threshold: number): void {
  setFireMode(world, input);
  updateSettle(world);
  const { soldier } = world;
  const { gun, aim } = soldier;
  if (!gun) return;
  // Only the zero-threshold range diagnostic may omit a magazine entirely.
  if (threshold !== 0) gun.mag ??= WEAPONS2[gun.id].mag;
  if (input.holdFire || (gun.mag !== undefined && gun.mag <= 0)) {
    cadence(gun, false);
    return;
  }

  // A tapped target can remain selected while hidden. Never fire at a substitute.
  const foe = soldier.hp > 0 && ready(world)
    ? world.foes.find(f => f.id === aim?.target) : undefined;
  // Only the zero-threshold range diagnostic pins a target beyond automatic acquisition.
  const chance = foe && foe.hp > 0 && !foe.surrendered && world.visible.includes(foe.id)
    && (threshold === 0 || dist(soldier.pos, foe.pos) <= sightLimit(gun))
    ? hitChance(world, soldier, foe, WEAPONS2[gun.id], gun.bloom) : 0;
  if (!foe || chance <= 0 || chance < threshold) {
    cadence(gun, false);
    return;
  }
  const capacity = WEAPONS2[gun.id].mag;
  const low = Math.floor(capacity * LOW_MAG_FRACTION2);
  cadence(gun, true, () => {
    cancelReload(world);
    if (gun.mag !== undefined) gun.mag -= 1;
    resolveShot(world, gun, foe, chance);
    if (capacity > 1 && gun.mag === low) {
      world.events.push({ type: 'low_mag', weapon: gun.id, left: low });
    }
    if (gun.mag === 0) {
      gun.burstShots = 0;
      world.events.push({ type: 'dry', weapon: gun.id });
      return false;
    }
    return foe.hp > 0;
  });
}

export function fire(world: World2, input: Input2): void {
  const { gun } = world.soldier;
  if (gun) runGun(world, input, WEAPONS2[gun.id].fire_at);
  else updateSettle(world);
}
