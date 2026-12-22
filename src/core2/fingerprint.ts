import type { Vec2, World2 } from './types.ts';

const centimetres = ({ x, y }: Vec2) => [Math.round(x * 100), Math.round(y * 100)];
const velocity = (vel?: Vec2) => vel ? [vel.x, vel.y] : null;

export function fingerprint2(world: World2): string {
  const { tick, status, rng, soldier, foes, cover, items } = world;
  const { gun, aim, tapped } = soldier;
  // Later phases must add new replay state here in a fixed field order.
  const state = JSON.stringify([
    [
      soldier.stamina, soldier.lockTicks, soldier.gait, soldier.stance,
      soldier.change ? [soldier.change.to, soldier.change.ticksLeft] : null,
      soldier.lastFullTick, soldier.tapArmed, soldier.stepDistance,
      soldier.action, soldier.load, soldier.heavy, soldier.tiredPending,
      velocity(soldier.vel),
      gun ? [gun.id, gun.mode, gun.bloom, gun.cooldown, gun.bloomIdleTicks, gun.burstShots, gun.shotsFired] : null,
      aim ? [aim.target, aim.settle, aim.settleTarget, aim.settleWeapon, aim.settleTick] : null,
      tapped ? [tapped.id, tapped.hiddenTicks] : null,
      soldier.lastAimTap,
    ],
    foes.map(f => [
      f.id, f.kind, centimetres(f.pos), f.facing, f.hp, f.stance, f.posture, f.aiming,
      f.surrendered, f.routine?.k, f.routine?.k === 'patrol' ? f.routine.points.map(centimetres) : null,
      velocity(f.vel),
    ]),
    cover.map(c => [c.id, c.hp]),
    items.map(i => [i.id, i.itemId, centimetres(i.pos), i.count]),
  ]);
  let hash = 0x811c9dc5;
  for (let i = 0; i < state.length; i++) {
    hash = Math.imul(hash ^ state.charCodeAt(i), 0x01000193);
  }
  return [
    tick, status, rng.s, ...centimetres(soldier.pos), soldier.hp, soldier.stance, hash >>> 0,
  ].join(':');
}
