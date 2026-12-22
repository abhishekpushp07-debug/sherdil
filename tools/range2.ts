import { readFileSync } from 'node:fs';
import { NEUTRAL } from '../src/core2/bot2.ts';
import { DT2 } from '../src/core2/data/index.ts';
import { defaultFireMode2, type WeaponId2, WEAPONS2 } from '../src/core2/data/weapons.ts';
import { runGun } from '../src/core2/fire.ts';
import { range } from '../src/core2/scenarios/range.ts';
import { createWorld2 } from '../src/core2/world.ts';

const maxTicks = Math.round(60 / DT2);
const trialRounds = 10_000;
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
  let loadedRounds = 0, roundsSpent = 0, kills = 0, dryEvents = 0, reloadEvents = 0;
  for (let seed = 1; seed <= trials; seed++) {
    const world = createWorld2(lane, seed, { settings: { autoReload: false } });
    const foe = world.foes[0]!;
    foe.hp = 100;
    const gun = { id: weapon, mode, bloom: 0, cooldown: 0, mag: trialRounds };
    world.soldier.gun = gun;
    loadedRounds += gun.mag;
    world.soldier.aim!.target = foe.id;
    world.visible.push(foe.id);
    while (foe.hp > 0 && world.tick < maxTicks) {
      world.events.length = 0;
      runGun(world, NEUTRAL, 0);
      world.tick++;
      for (const event of world.events) {
        if (event.type === 'shot') totalShots++;
        if (event.type === 'hit' && totalShots <= shotLimit) hits++;
        if (event.type === 'kill') kills++;
        if (event.type === 'dry') dryEvents++;
        if (event.type.startsWith('reload_')) reloadEvents++;
      }
    }
    roundsSpent += trialRounds - gun.mag;
    ticks += world.tick;
    if (foe.hp > 0) capped++;
  }
  const shots = Math.min(totalShots, shotLimit);
  return {
    trials, shots, totalShots, hits, hitRate: shots ? hits / shots : 0, ttkSeconds: ticks * DT2 / trials,
    capped, kills, loadedRounds, roundsSpent, dryEvents, reloadEvents,
  };
}

type Design = {
  id: WeaponId2; dmg: number; rpm: number; burst: [number, number]; settle: number;
  r_opt: number; r_max: number; acc: number; bloom: number; recover: number;
};
type Row = { weapon: WeaponId2; metres: number; hitRate: number; ttkSeconds: number };

/** Independent 30 Hz design calculation. Each state holds the probability of being alive with k hits. */
export function expected(w: Design, metres: number) {
  if (metres > w.r_max + w.r_max * 0.15) return { hitRate: 0, ttkSeconds: 60 };
  const range = metres <= w.r_opt ? 1 : Math.max(0.35, 1 - 0.65 * (metres - w.r_opt) / (w.r_max - w.r_opt));
  const [rounds, pause] = w.burst;
  if (!(w.dmg > 0 && w.rpm > 0 && rounds >= 1 && pause > 0)) throw new RangeError(`Invalid design for ${w.id}`);
  const first = Math.max(1, Math.ceil(w.settle * 30));
  const recoveryDelay = Math.ceil(1.5 * 1800 / w.rpm);
  const alive = new Float64Array(Math.ceil(100 / w.dmg));
  alive[0] = 1;
  let last = 0, bloom = 0, shots = 0, hits = 0, ticks = 0;
  for (let index = 0; ; index++) {
    const pauses = Math.floor(index / rounds);
    const tick = first + Math.floor((index - pauses) * 1800 / w.rpm + pauses * (pause * 30));
    if (!Number.isFinite(tick) || tick > 1800) break;

    // Aim uses the bloom before this tick's recovery. The shot adds bloom afterward.
    const gap = tick - last;
    bloom = Math.max(0, bloom - Math.max(0, gap - recoveryDelay) * w.recover / 30);
    const chance = Math.min(0.95, Math.max(0.02, w.acc * range * (1 - bloom)));
    if (gap >= recoveryDelay) bloom = Math.max(0, bloom - w.recover / 30);
    bloom = Math.min(0.6, bloom + w.bloom);
    last = tick;

    const survival = alive.reduce((sum, p) => sum + p, 0);
    shots += survival;
    hits += survival * chance;
    ticks += tick * alive[alive.length - 1]! * chance;
    for (let k = alive.length - 1; k >= 0; k--) {
      alive[k] = alive[k]! * (1 - chance) + (k === 0 ? 0 : alive[k - 1]! * chance);
    }
  }
  for (const p of alive) ticks += p * 1800;
  return { hitRate: hits / shots, ttkSeconds: ticks / 30 };
}

export function compare(
  design: readonly Design[], rows: readonly Row[], selected = design.filter(w => w.rpm > 0).map(w => w.id),
): string[] {
  const errors: string[] = [];
  const extra = new Set(rows);
  if (!selected.length) errors.push('Expected at least one ranged weapon, measured none');
  for (const id of selected) {
    const w = design.find(row => row.id === id);
    if (!w) {
      errors.push(`${id} expected a design row, measured none`);
      continue;
    }
    for (const m of [w.r_opt / 2, w.r_opt, (w.r_opt + w.r_max) / 2]) {
      const matches = rows.filter(row => row.weapon === id && row.metres === m);
      const label = `${id} ${m} m`;
      if (matches.length !== 1) {
        errors.push(`${label} expected one result, measured ${matches.length}`);
        continue;
      }
      const actual = matches[0]!;
      extra.delete(actual);
      const rule = expected(w, m);
      for (const [metric, value, reference, minimum] of [
        ['hit%', actual.hitRate * 100, rule.hitRate * 100, 0],
        ['ttk_s', actual.ttkSeconds, rule.ttkSeconds, 1 / 30],
      ] as const) {
        if (!Number.isFinite(value) || !Number.isFinite(reference)
            || Math.abs(value - reference) > Math.max(0.1 * reference, minimum)) {
          errors.push(`${label} ${metric} expected ${reference}, measured ${value}`);
        }
      }
    }
  }
  for (const row of extra) errors.push(`${row.weapon} ${row.metres} m expected no extra result, measured one`);
  return errors;
}

if (import.meta.main) {
  const args = process.argv.slice(2);
  const [name = 'all', count = '2000'] = args.filter(arg => arg !== '--check');
  const selected = guns.filter(id => name === 'all' || name === id);
  if (!selected.length) throw new RangeError(`Choose all or ${guns.join(', ')}`);
  const rows: Row[] = [];
  console.log('weapon metres hit% ttk_s');
  for (const id of selected) {
    for (const metres of distances(id)) {
      const result = measure(id, metres, Number(count));
      rows.push({ weapon: id, metres, ...result });
      console.log(id, metres, (100 * result.hitRate).toFixed(2), result.ttkSeconds.toFixed(3));
      if (result.capped) console.warn(`${id} ${metres} m trials capped at 60 s: ${result.capped}/${result.trials}`);
    }
  }
  if (args.includes('--check')) {
    const design: Design[] = JSON.parse(readFileSync(new URL('../design2/weapons.json', import.meta.url), 'utf8'));
    const failures = compare(design, rows, name === 'all' ? undefined : selected);
    for (const failure of failures) console.error(failure);
    if (failures.length) process.exitCode = 1;
  }
}
