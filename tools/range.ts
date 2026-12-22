import { updateSaathi, updateShots } from '../src/core/combat.ts';
import { DT, MAX_WEAPON_LEVEL, SAATHI, SAATHI_ORDER, SAATHI_SLOTS, WEAPON_IDS, WEAPONS } from '../src/core/data/arsenal.ts';
import { createWorld, step } from '../src/core/sim.ts';
import type { MissionDef, Placed, SaathiKind, WeaponId, World } from '../src/core/types.ts';

const start = { x: 500, y: 500 };
const range: MissionDef = {
  id: 0, key: 'range', name: 'Practice range', part: 1,
  size: { w: 1000, h: 1000 }, start,
  objective: { kind: 'survive', seconds: Infinity },
  modifiers: { night: null, shelling: null, blizzard: null, rockfall: null, march: false },
  placed: [70, 220, 320].map((distance): Placed => ({
    kind: 'sipahi', pos: { x: start.x + distance, y: start.y }, facing: Math.PI, target: false,
  })),
  waves: [], obstacles: [], boxes: [], drops: [], radio: [],
  scale: { hp: 1, dmg: 1, growth: 0 }, maxAlive: 3,
  par: { seconds: 0, kills: 0, hpLoss: 0 }, reward: { kind: 'coins', amount: 0 }, coins: 0,
};

export function makeRange(): World {
  const w = createWorld(range, 1999, { weapons: ['insas'], passives: [], saathi: [] });
  for (const dummy of w.enemies) {
    dummy.fixed = true;
    dummy.hp = dummy.maxHp = 1_000_000;
  }
  return w;
}

function pinDummies(w: World): void {
  for (let i = 0; i < w.enemies.length; i++) {
    const dummy = w.enemies[i]!;
    const { pos } = range.placed[i]!;
    dummy.pos.x = pos.x;
    dummy.pos.y = pos.y;
  }
}

export function tickRange(w: World): void {
  pinDummies(w);
  for (const dummy of w.enemies) dummy.hp = dummy.maxHp;
  w.p.hp = w.p.maxHp;
  w.p.xp = 0;
  step(w, { mx: 0, my: 0, pick: -1 });
  // Restore the marks after the normal enemy movement, keeping the damage recorded by step.
  pinDummies(w);
}

export function measureSaathi(kind: SaathiKind): number {
  const w = makeRange();
  const slot = SAATHI_SLOTS[0];
  const pos = { x: w.p.pos.x + slot.x, y: w.p.pos.y + slot.y };
  w.saathi.push({ kind, pos, cd: 0 });
  w.enemies.length = 1;
  w.enemies[0]!.pos = { x: pos.x + 100, y: pos.y };

  const seconds = 60;
  const ticks = Math.round(seconds / DT);
  for (let tick = 0; tick < ticks; tick++) {
    w.events.length = 0;
    updateSaathi(w);
    updateShots(w);
  }
  return w.stats.damageDealt / seconds;
}

type Targets = 'one' | 'all' | 'rotating';

export function runRange(weapon: WeaponId, level: number, targets: Targets) {
  const w = makeRange();
  // The weapon tables describe one target. Keep the original three-target
  // measurement available for group damage and piercing comparisons.
  if (targets !== 'all') w.enemies.length = 1;
  const { pattern, levels } = WEAPONS[weapon];
  if (targets === 'rotating' && pattern !== 'radial' && pattern !== 'orbit') {
    throw new Error('The rotating target checks only radial bursts and orbit contact');
  }
  for (const id of WEAPON_IDS) w.p.weapons[id] = 0;
  w.p.weapons[weapon] = level;

  const radius = pattern === 'orbit' ? levels[level - 1]!.area : 70;
  let firstBlast = 0, firstCount = 0, blasts = 0;
  let waiting = false;
  const seconds = 60;
  const ticks = Math.round(seconds / DT);
  for (let tick = 0; tick < ticks; tick++) {
    if (targets !== 'rotating') {
      tickRange(w);
      // One target can receive several staggered hits from the same trigger.
      // Measure the first impact separately while keeping the full result.
      if (targets === 'one') for (const event of w.events) {
        if (event.type === 'fire' && event.weapon === weapon) waiting = true;
        if (event.type !== 'boom' || event.tag !== weapon) continue;
        blasts++;
        if (!waiting) continue;
        firstCount++;
        const dummy = w.enemies[0]!;
        firstBlast += dummy.maxHp - dummy.hp;
        waiting = false;
      }
      continue;
    }
    // Follow a blade at its orbit radius or a spoke at 70 px. The mark moves
    // with the ring, independently of whether a burst fired or a hit landed.
    const dummy = w.enemies[0]!;
    const angle = pattern === 'orbit' ? w.p.orbit : w.p.orbit / 2;
    dummy.pos.x = w.p.pos.x + radius * Math.cos(angle);
    dummy.pos.y = w.p.pos.y + radius * Math.sin(angle);
    dummy.hp = dummy.maxHp;
    step(w, { mx: 0, my: 0, pick: -1 });
  }
  return { total: w.stats.damageDealt / seconds, first: firstBlast / seconds, firstCount, blasts };
}

export function measureWeapon(weapon: WeaponId, level: number, targets: Targets = 'all'): number {
  return runRange(weapon, level, targets).total;
}

function printMeasurement(weapon: WeaponId, level: number): void {
  const result = runRange(weapon, level, 'one');
  const fixed = result.total.toFixed(2);
  if (WEAPONS[weapon].pattern === 'radial' || WEAPONS[weapon].pattern === 'orbit') {
    const rotating = measureWeapon(weapon, level, 'rotating').toFixed(2);
    console.log(`${weapon} level ${level} fixed ${fixed} DPS, rotating ${rotating} DPS`);
  } else if (result.blasts) {
    console.log(`${weapon} level ${level} total ${fixed} DPS, first blast ${result.first.toFixed(2)} DPS (${result.firstCount} of ${result.blasts})`);
  } else console.log(`${weapon} level ${level} ${fixed} DPS`);
}

function main(name: string | undefined, levelText: string | undefined): number {
  if (name === 'saathi') {
    if (levelText === 'all') {
      let valid = true;
      for (const kind of SAATHI_ORDER) {
        const { damage, shots, cooldown } = SAATHI[kind];
        const expected = damage * shots / cooldown;
        const measured = measureSaathi(kind);
        const gap = 100 * Math.abs(measured - expected) / expected;
        if (!Number.isFinite(gap) || gap > 10) valid = false;
        console.log(`saathi ${kind} ${measured.toFixed(2)} DPS, table ${expected.toFixed(2)}, gap ${gap.toFixed(2)}%`);
      }
      return valid ? 0 : 1;
    }
    const kind = SAATHI_ORDER.find((candidate) => candidate === levelText);
    if (!kind) {
      console.error(`Usage: node tools/range.ts saathi <kind|all>. Choose ${SAATHI_ORDER.join(', ')}.`);
      return 1;
    }
    console.log(`saathi ${kind} ${measureSaathi(kind).toFixed(2)} DPS`);
    return 0;
  }
  if (name === 'all') {
    for (const weapon of WEAPON_IDS) for (const level of [1, 4, MAX_WEAPON_LEVEL]) printMeasurement(weapon, level);
    return 0;
  }

  const weapon = WEAPON_IDS.find((id) => id === name);
  if (!weapon) {
    console.error(name === undefined ? 'Usage: node tools/range.ts <weapon> <level>, all, or saathi <kind|all>' :
      `Unknown weapon ${name}. Choose ${WEAPON_IDS.join(', ')} or all.`);
    return 1;
  }
  const level = Number(levelText);
  if (!Number.isInteger(level) || level < 1 || level > MAX_WEAPON_LEVEL) {
    console.error(`Level must be an integer from 1 to ${MAX_WEAPON_LEVEL}.`);
    return 1;
  }
  printMeasurement(weapon, level);
  return 0;
}

if (import.meta.main) process.exitCode = main(process.argv[2], process.argv[3]);
