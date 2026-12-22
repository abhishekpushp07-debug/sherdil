import { angleDiff, clamp, dist } from '../core/geom.ts';
import {
  AIM_CHANCE2, AIM_RANGE2, AIM_RUN_FACTOR2, AIM_TARGET2, eyeOf, SIGHT_LIMIT, STANCE2, TARGET_BAND_METRES,
  TAPPED_HIDDEN_TICKS,
} from './data/index.ts';
import { WEAPON_PER_ROUND2, WEAPONS2 } from './data/weapons.ts';
import { lineOfSight } from './los.ts';
import type { Foe, Input2, Soldier, Stance, World2 } from './types.ts';
import { heightFactor } from './vision.ts';

export function rangeFactor(weapon: { r_opt: number; r_max: number }, metres: number, boost = 1): number {
  const { tail, cutoffExtension } = AIM_RANGE2;
  const { r_opt, r_max } = weapon;
  const extra = boost - 1;
  const optimal = r_opt + r_opt * extra;
  if (metres <= optimal) return 1;
  // Extend the base range before boosting to preserve the inclusive cutoff.
  const cutoff = (r_max + r_max * cutoffExtension) * boost;
  if (metres > cutoff) return 0;
  const maximum = r_max + r_max * extra;
  if (metres >= maximum) return tail;
  return 1 - (1 - tail) * (metres - optimal) / (maximum - optimal);
}

export function stanceFactor(stance: Stance): number {
  return STANCE2[stance].accuracy;
}

export function moveFactor(weapon: { move: number }, gait: Soldier['gait']): number {
  if (gait === 'sprint') return 0;
  if (gait === 'run') return weapon.move * AIM_RUN_FACTOR2;
  if (gait === 'walk') return weapon.move;
  return 1;
}

export function targetFactor(world: World2, shooter: Soldier | Foe, target: Soldier | Foe): number {
  const { exposed, crossing, prone, peeking, crossSpeed, crossSlope, shieldHalfAngle } = AIM_TARGET2;
  if (!lineOfSight(world, shooter.pos, eyeOf(shooter), target.pos, eyeOf(target))) return 0;

  const dx = shooter.pos.x - target.pos.x;
  const dy = shooter.pos.y - target.pos.y;
  if ('posture' in target) {
    if (target.posture === 'shield' && (dx !== 0 || dy !== 0)
      && Math.abs(angleDiff(target.facing, Math.atan2(dy, dx))) <= shieldHalfAngle) return 0;
    if (target.posture === 'peek') return peeking;
  }
  if (target.stance === 'prone') return prone;

  const { vel } = target;
  if (!vel || vel.x * vel.x + vel.y * vel.y <= crossSpeed * crossSpeed) return exposed;
  const across = Math.abs(dx * vel.y - dy * vel.x);
  const along = Math.abs(dx * vel.x + dy * vel.y);
  return across > along * crossSlope ? crossing : exposed;
}

export function actionAllowsAim({ action, gun }: Soldier): boolean {
  return !action || action === 'none'
    || (typeof action === 'object' && action.k === 'reload' && gun != null && WEAPON_PER_ROUND2[gun.id]);
}

export function hitChance(
  world: World2, shooter: Soldier | Foe, target: Soldier | Foe,
  weapon: { acc: number; r_opt: number; r_max: number; move: number }, bloom = 0,
): number {
  if ('action' in shooter && !actionAllowsAim(shooter)) return 0;
  const move = moveFactor(weapon, 'gait' in shooter ? shooter.gait : undefined);
  if (!move) return 0;
  const height = heightFactor(world, shooter.pos, target.pos);
  const range = rangeFactor(weapon, dist(shooter.pos, target.pos), height);
  if (!range) return 0;
  const exposure = targetFactor(world, shooter, target);
  if (!exposure) return 0;
  const chance = weapon.acc * height * range * stanceFactor(shooter.stance) * move * (1 - bloom) * exposure;
  return clamp(chance, AIM_CHANCE2.min, AIM_CHANCE2.max);
}

export function sightLimit(gun: NonNullable<Soldier['gun']>): number {
  return SIGHT_LIMIT[WEAPONS2[gun.id].sight];
}

function higherThreat(world: World2, a: Foe, b: Foe): boolean {
  if (a.aiming !== b.aiming) return a.aiming;
  const { soldier } = world;
  const current = soldier.aim?.target;
  if (a.id === current || b.id === current) return a.id === current;
  const bandA = Math.floor(dist(soldier.pos, a.pos) / TARGET_BAND_METRES);
  const bandB = Math.floor(dist(soldier.pos, b.pos) / TARGET_BAND_METRES);
  if (bandA !== bandB) return bandA < bandB;
  const exposure = targetFactor(world, soldier, a) - targetFactor(world, soldier, b);
  return exposure === 0 ? a.id < b.id : exposure > 0;
}

export function pickTarget(world: World2): Foe['id'] | null {
  const { soldier, visible } = world;
  const { gun } = soldier;
  if (!gun || !visible.length || soldier.hp <= 0) return null;
  const limit = sightLimit(gun);
  let best: Foe | null = null;
  for (const foe of world.foes) {
    if (foe.hp <= 0 || foe.surrendered || !visible.includes(foe.id)) continue;
    if (dist(soldier.pos, foe.pos) > limit) continue;
    if (hitChance(world, soldier, foe, WEAPONS2[gun.id], gun.bloom) <= 0) continue;
    if (!best || higherThreat(world, foe, best)) best = foe;
  }
  return best?.id ?? null;
}

export function updateTarget(world: World2, { tap }: Input2): void {
  const { soldier, foes, visible } = world;
  const { aim } = soldier;
  if (!aim) return;

  if (tap !== (soldier.lastAimTap ?? null)) {
    soldier.lastAimTap = tap;
    if (tap !== null && visible.includes(tap)
      && foes.some((foe) => foe.id === tap && foe.hp > 0 && !foe.surrendered)) {
      soldier.tapped = { id: tap, hiddenTicks: 0 };
    }
  }

  const { tapped } = soldier;
  if (tapped) {
    const foe = foes.find(({ id }) => id === tapped.id);
    if (foe && foe.hp > 0 && !foe.surrendered) {
      tapped.hiddenTicks = visible.includes(tapped.id) ? 0 : tapped.hiddenTicks + 1;
      if (tapped.hiddenTicks < TAPPED_HIDDEN_TICKS) {
        aim.target = tapped.id;
        return;
      }
    }
    soldier.tapped = null;
  }

  aim.target = pickTarget(world);
}

export function forgetDeadFoe({ soldier, visible }: World2, id: Foe['id']): void {
  const { aim } = soldier;
  if (aim?.target === id) {
    aim.target = null;
    aim.settle = 0;
    delete aim.settleTarget;
    delete aim.settleWeapon;
  }
  if (soldier.tapped?.id === id) soldier.tapped = null;
  const index = visible.indexOf(id);
  if (index >= 0) visible.splice(index, 1);
}
