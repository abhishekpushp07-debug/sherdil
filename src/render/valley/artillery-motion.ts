import { DT } from '../../core/data/arsenal.ts';
import { ENEMIES } from '../../core/data/enemies.ts';
import type { Enemy, World } from '../../core/types.ts';

const SETTLE_TICKS = 9;

export function artilleryMotion(recoil: (amount: number) => void) {
  let last = -1, prior = Infinity, fired = -Infinity;

  function reset() {
    last = -1;
    prior = Infinity;
    fired = -Infinity;
    recoil(0);
  }

  function update(world: World, gun: Enemy) {
    const { tick } = world;
    if (tick === last) return;
    if (tick < last) reset();
    // Only the firing gun resets its cooldown. Confirm a matching hostile
    // shell, even when several simulation steps preceded this draw. The fuse
    // spends its first tick on launch, the cooldown starts on the next one.
    const attack = ENEMIES.top.attack;
    if (gun.cd > prior && attack.kind === 'shell') {
      const age = Math.round((attack.cooldown - gun.cd) / DT);
      if (age >= 0 && age < SETTLE_TICKS && tick - age > last && world.blasts.some(b =>
        b.side === 'them' && b.tag === 'shell' && b.total === attack.fuse &&
        b.r === attack.radius && Math.round((b.total - b.fuse) / DT) === age + 1
      )) fired = tick - age;
    }
    last = tick;
    prior = gun.cd;
    if (fired === -Infinity) return;
    const age = tick - fired;
    // Rapid kick, then a smooth return with zero speed at each end.
    if (age >= SETTLE_TICKS) {
      recoil(0);
      fired = -Infinity;
    } else {
      const t = (age - 1) / (SETTLE_TICKS - 1);
      recoil(age === 0 ? .78 : 1 - t*t*(3 - 2*t));
    }
  }
  return { update, reset };
}
