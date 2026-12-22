import { NEUTRAL } from '../src/core2/bot2.ts';
import { DT2 } from '../src/core2/data/index.ts';
import { defaultFireMode2, type WeaponId2, WEAPONS2 } from '../src/core2/data/weapons.ts';
import { runGun } from '../src/core2/fire.ts';
import { range } from '../src/core2/scenarios/range.ts';
import { createWorld2 } from '../src/core2/world.ts';

const maxTicks = Math.round(60 / DT2);
export const guns = (Object.keys(WEAPONS2) as WeaponId2[]).filter(id => WEAPONS2[id].rpm > 0);

export function distances(id: WeaponId2): number[] {
  const { r_opt, r_max } = WEAPONS2[id];
  return [r_opt / 2, r_opt, (r_opt + r_max) / 2];
}

/** Sample the first shotLimit rounds for accuracy. Every trial contributes its elapsed time, capped at 60 s. */
export function measure(weapon: WeaponId2, metres: number, trials: number, shotLimit = Infinity) {
  if (!guns.includes(weapon)) throw new RangeError('Expected a ranged gun');
  if (!Number.isFinite(metres) || metres < 0) throw new RangeError('Expected a non-negative distance');
  if (!Number.isSafeInteger(trials) || trials <= 0) throw new RangeError('Expected a positive trial count');
  if (shotLimit !== Infinity && (!Number.isSafeInteger(shotLimit) || shotLimit <= 0)) {
    throw new RangeError('Expected a positive shot limit');
  }

  const base = range();
  const pos = { x: base.soldier.x + metres, y: base.soldier.y };
  const lane = {
    ...base, size: { w: Math.max(base.size.w, pos.x + 1), h: base.size.h },
    cover: [], items: [], foes: [{ ...base.foes[0]!, pos }],
  };
  const mode = defaultFireMode2(weapon)!;
  let totalShots = 0, hits = 0, ticks = 0, capped = 0;
  for (let seed = 1; seed <= trials; seed++) {
    const world = createWorld2(lane, seed);
    const foe = world.foes[0]!;
    foe.hp = 100;
    world.soldier.gun = { id: weapon, mode, bloom: 0, cooldown: 0 };
    world.soldier.aim!.target = foe.id;
    world.visible.push(foe.id);
    while (foe.hp > 0 && world.tick < maxTicks) {
      world.events.length = 0;
      runGun(world, NEUTRAL, 0);
      world.tick++;
      for (const event of world.events) {
        if (event.type === 'shot') totalShots++;
        if (event.type === 'hit' && totalShots <= shotLimit) hits++;
      }
    }
    ticks += world.tick;
    if (foe.hp > 0) capped++;
  }
  const shots = Math.min(totalShots, shotLimit);
  return { trials, shots, totalShots, hits, hitRate: shots ? hits / shots : 0, ttkSeconds: ticks * DT2 / trials, capped };
}

if (import.meta.main) {
  const [name = 'all', count = '2000'] = process.argv.slice(2);
  const selected = guns.filter(id => name === 'all' || name === id);
  if (!selected.length) throw new RangeError(`Choose all or ${guns.join(', ')}`);
  console.log('weapon metres hit% ttk_s');
  for (const id of selected) {
    for (const metres of distances(id)) {
      const result = measure(id, metres, Number(count));
      console.log(id, metres, (100 * result.hitRate).toFixed(2), result.ttkSeconds.toFixed(3));
      if (result.capped) console.warn(`${id} ${metres} m trials capped at 60 s: ${result.capped}/${result.trials}`);
    }
  }
}
